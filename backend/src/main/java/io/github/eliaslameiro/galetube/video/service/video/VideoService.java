package io.github.eliaslameiro.galetube.video.service.video;

import io.github.eliaslameiro.galetube.shared.security.Permission;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.storage.PresignedUpload;
import io.github.eliaslameiro.galetube.shared.storage.StorageService;
import io.github.eliaslameiro.galetube.shared.storage.StoredObject;
import io.github.eliaslameiro.galetube.shared.storage.StoredFolderDiscardedEvent;
import io.github.eliaslameiro.galetube.user.service.user.UserService;
import io.github.eliaslameiro.galetube.video.config.video.VideoProperties;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.dto.video.CreateVideoRequest;
import io.github.eliaslameiro.galetube.video.dto.video.CreateVideoResponse;
import io.github.eliaslameiro.galetube.video.dto.video.UpdateVideoRequest;
import io.github.eliaslameiro.galetube.video.dto.upload.UploadRequest;
import io.github.eliaslameiro.galetube.video.dto.upload.UploadResponse;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import io.github.eliaslameiro.galetube.video.event.VideoDeletedEvent;
import io.github.eliaslameiro.galetube.video.exception.upload.InvalidUploadException;
import io.github.eliaslameiro.galetube.video.exception.video.VideoAccessDeniedException;
import io.github.eliaslameiro.galetube.video.exception.upload.VideoFileNotUploadedException;
import io.github.eliaslameiro.galetube.video.exception.video.VideoNotFoundException;
import io.github.eliaslameiro.galetube.video.messaging.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.Collection;
import java.util.Arrays;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class VideoService {

    private final VideoRepository videoRepository;
    private final UserService userService;
    private final StorageService storageService;
    private final VideoProperties videoProperties;
    private final ApplicationEventPublisher events;
    private final VideoViewCounter viewCounter;
    private static final Logger auditoria = LoggerFactory.getLogger("AUDITORIA");

    private static final String AUTOR_DESCONOCIDO = "[usuario eliminado]";
    private static final int MAX_PALABRAS_BUSQUEDA = 10;
    private static final int MIN_LETRAS_INDEXADAS = 3;
    private static final Set<String> PALABRAS_NO_INDEXADAS = Set.of(
            "about", "are", "com", "for", "from", "how", "that", "the", "this",
            "und", "was", "what", "when", "where", "who", "will", "with", "www");

    @Transactional
    public CreateVideoResponse create(Requester requester, CreateVideoRequest request) {
        validarSubida(request.contentType(), request.sizeBytes());

        Video video = new Video(
                requester.id(),
                request.title(),
                request.description(),
                request.visibility());

        Video saved = videoRepository.saveAndFlush(video);

        PresignedUpload upload = storageService.presignUpload(
                saved.prepareUpload(), request.contentType(), request.sizeBytes());

        return new CreateVideoResponse(toResponse(saved), UploadResponse.from(upload));
    }

    @Transactional
    public UploadResponse renewUploadUrl(UUID videoId, Requester requester, UploadRequest request) {
        Video video = findOwnVideoOrThrow(videoId, requester);
        validarSubida(request.contentType(), request.sizeBytes());

        PresignedUpload upload = storageService.presignUpload(
                video.prepareUpload(), request.contentType(), request.sizeBytes());

        return UploadResponse.from(upload);
    }

    @Transactional
    public VideoResponse completeUpload(UUID videoId, Requester requester) {
        Video video = findOwnVideoOrThrow(videoId, requester);

        StoredObject stored = Optional.ofNullable(video.getStorageKey())
                .flatMap(storageService::find)
                .orElseThrow(() -> new VideoFileNotUploadedException(videoId));

        video.markAsProcessing(stored.contentType(), stored.sizeBytes());
        events.publishEvent(new VideoUploadedEvent(video.getId()));

        videoRepository.flush();
        return toResponse(video);
    }

    @Transactional(readOnly = true)
    public VideoResponse getById(UUID videoId, Requester requester) {
        return toResponse(findVisibleOrThrow(videoId, requester));
    }

    @Transactional 
    public void ensureVisible(UUID videoId, Requester requester) {
        findVisibleOrThrow(videoId, requester);
    }

    @Transactional(readOnly = true)
    public UUID getOwnerId(UUID videoId) {
        return videoRepository.findById(videoId)
                .map(Video::getOwnerId)
                .orElseThrow(() -> new VideoNotFoundException("No existe el vídeo con id " + videoId));
    }

    @Transactional(readOnly = true)
    public Page<VideoResponse> listPublic (Pageable pageable) {
        return conAutores(videoRepository.findByVisibilityAndStatus(Visibility.PUBLIC, VideoStatus.READY, pageable));
    }


    @Transactional(readOnly = true)
    public Page<VideoResponse> search (String query, Pageable pageable){
        Pageable sinOrden = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()); // Quitar posible orden por defecto del Pageable
        String terminos = terminosDeBusqueda(query);

        if (terminos.isEmpty()) {
            return Page.empty(sinOrden);
        }

        return conAutores(videoRepository.searchPublic(terminos, sinOrden));
    }

    static String terminosDeBusqueda(String query) {
        return Arrays.stream(query.split("[^\\p{L}\\p{N}]+"))
                .filter(palabra -> !palabra.isEmpty())
                .limit(MAX_PALABRAS_BUSQUEDA)
                .map(palabra -> (estaIndexada(palabra) ? "+" : "") + palabra + "*")
                .collect(Collectors.joining(" "));
    }

    private static boolean estaIndexada(String palabra){
        return palabra.length() >= MIN_LETRAS_INDEXADAS && !PALABRAS_NO_INDEXADAS.contains(palabra.toLowerCase(Locale.ROOT));
    }

    @Transactional(readOnly = true)
    public Page<VideoResponse> listPublicByOwners(Collection<UUID> ownerIds, Pageable pageable) {
        if (ownerIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return conAutores(videoRepository.findByOwnerIdInAndVisibilityAndStatus(
                ownerIds, Visibility.PUBLIC, VideoStatus.READY, pageable));
    }

    private Page<VideoResponse> conAutores(Page<Video> page) {
        Set<UUID> ownerIds = page.getContent().stream()
                .map(Video::getOwnerId)
                .collect(Collectors.toSet());

        return conVisitas(page, userService.getUsernamesByIds(ownerIds));
    }

    private Page<VideoResponse> conVisitas(Page<Video> page, Map<UUID, String> usernames) {
        Map<UUID, Long> visitas = viewCounter.countByVideoIds(
                page.getContent().stream().map(Video::getId).toList());

        return page.map(video -> toResponse(
                video,
                usernames.getOrDefault(video.getOwnerId(), AUTOR_DESCONOCIDO),
                visitas.getOrDefault(video.getId(), 0L)));
    }

    @Transactional
    public VideoResponse update(UUID videoId, Requester requester, UpdateVideoRequest request) {
        Video video = findVisibleOrThrow(videoId, requester);

        exigirPermiso(video, requester, Permission.EDIT_ANY_VIDEO, "editar");

        if (request.title() != null) {
            video.rename(request.title());
        }
        if (request.description() != null) {
            video.changeDescription(request.description());
        }
        if (request.visibility() != null) {
            video.changeVisibility(request.visibility());
        }

        videoRepository.flush();
        return toResponse(video);
    }

    @Transactional
    public void delete(UUID videoId, Requester requester) {
        Video video = findVisibleOrThrow(videoId, requester);

        exigirPermiso(video, requester, Permission.DELETE_ANY_VIDEO, "eliminar");

        videoRepository.delete(video);

        events.publishEvent(new VideoDeletedEvent(videoId));
        events.publishEvent(new StoredFolderDiscardedEvent(Video.folderFor(video.getId())));
    }

    @Transactional(readOnly = true)
    public Page<VideoResponse> listMine(UUID ownerId, Pageable pageable) {
        Page<Video> page = videoRepository.findByOwnerId(ownerId, pageable);

        String username = userService.findUsernameById(ownerId).orElse(AUTOR_DESCONOCIDO);

        return conVisitas(page, Map.of(ownerId, username));
    }

    private Video findVisibleOrThrow(UUID videoId, Requester requester) {
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new VideoNotFoundException("No existe el vídeo con id " + videoId));

        boolean oculto = video.getVisibility() == Visibility.PRIVATE || video.getStatus() != VideoStatus.READY;

        if (oculto && !esDueno(video, requester)) {
            if (requester == null || !requester.can(Permission.VIEW_ANY_VIDEO)) {
                throw new VideoNotFoundException("No existe el vídeo con id " + videoId);
            }
            auditar("ver", Permission.VIEW_ANY_VIDEO, requester, video);
        }

        return video;
    }

    private VideoResponse toResponse(Video video) {
        String username = userService.findUsernameById(video.getOwnerId()).orElse(AUTOR_DESCONOCIDO);
        long visitas = viewCounter.countByVideoIds(List.of(video.getId())).getOrDefault(video.getId(), 0L);

        return toResponse(video, username, visitas);
    }

    private VideoResponse toResponse(Video video, String authorUsername, long viewCount) {
        URI miniatura = video.getThumbnailKey() == null
            ? null
            : storageService.presignDownload(video.getThumbnailKey());
        URI reproduccion = video.getPlaybackKey() == null
            ? null
            : storageService.presignDownload(video.getPlaybackKey(), videoProperties.playbackUrlExpiration());

        return VideoResponse.from(video, authorUsername, viewCount, miniatura, reproduccion);
    }

    private boolean esDueno(Video video, Requester requester) {
        return requester !=null && requester.is(video.getOwnerId());
    }

    private void exigirPermiso(Video video, Requester requester, Permission permission, String accion) {
        if (esDueno(video, requester)) {
            return;
        }
        if (requester == null || !requester.can(permission)) {
            throw new VideoAccessDeniedException("No puedes " + accion + " un vídeo que no es tuyo");
        }
        auditar(accion, permission, requester, video);
    }

    private void auditar(String accion, Permission permission, Requester requester, Video video) {
        auditoria.warn("accion={} permiso={} usuario={} rol={} video={} propietario={}",
                accion, permission, requester.id(), requester.role(), video.getId(), video.getOwnerId());
    }

    private Video findOwnVideoOrThrow(UUID videoId, Requester requester) {
        Video video = findVisibleOrThrow(videoId, requester);
        if (!esDueno(video, requester)) {
            throw new VideoAccessDeniedException("Solo el autor puede subir el fichero de su vídeo");
        }
        return video;
    }

    private void validarSubida(String contentType, long sizeBytes) {
        if (!videoProperties.allowedContentTypes().contains(contentType)) {
            throw new InvalidUploadException("Tipo de fichero no permitido: " + contentType);
        }
        if (sizeBytes > videoProperties.maxUploadSize().toBytes()) {
            throw new InvalidUploadException(
                    "El fichero supera el tamaño máximo de " + videoProperties.maxUploadSize().toMegabytes() + " MB");
        }
    }
}

