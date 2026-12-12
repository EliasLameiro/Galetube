package io.github.eliaslameiro.galetube.video.service.processing;

import io.github.eliaslameiro.galetube.shared.storage.StorageService;
import io.github.eliaslameiro.galetube.shared.storage.StoredFolderDiscardedEvent;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.processing.ProcessingWorkspace;
import io.github.eliaslameiro.galetube.video.processing.VideoMetadata;
import io.github.eliaslameiro.galetube.video.processing.VideoProbe;
import io.github.eliaslameiro.galetube.video.processing.VideoTranscoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoProcessingService {

    private static final String FICHERO_ORIGINAL = "original";
    private static final String FICHERO_VIDEO = "720p.mp4";
    private static final String FICHERO_MINIATURA = "thumbnail.jpg";

    private final VideoRepository videoRepository;
    private final StorageService storageService;
    private final VideoProbe videoProbe;
    private final VideoTranscoder videoTranscoder;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher events;

    public void process(UUID videoId) {
        String claveOriginal = transactionTemplate.execute(status -> originalPendiente(videoId)); // Se ejecuta en una transacción para asegurar que el estado del vídeo no cambie mientras se obtiene la clave del fichero original
        if (claveOriginal == null) {
            return;
        }

        String claveVideo = Video.keyFor(videoId, FICHERO_VIDEO);
        String claveMiniatura = Video.keyFor(videoId, FICHERO_MINIATURA);

        try (ProcessingWorkspace workspace = ProcessingWorkspace.create()) {
            Path original = workspace.file(FICHERO_ORIGINAL);
            Path video = workspace.file(FICHERO_VIDEO);
            Path miniatura = workspace.file(FICHERO_MINIATURA);

            storageService.download(claveOriginal, original);
            VideoMetadata metadata = videoProbe.probe(original);
            videoTranscoder.transcode(original, metadata, video);
            videoTranscoder.thumbnail(original, metadata, miniatura);
            storageService.upload(claveVideo, video, "video/mp4");
            storageService.upload(claveMiniatura, miniatura, "image/jpeg");

            transactionTemplate.executeWithoutResult(status ->
                    marcarListo(videoId, metadata.duration(), claveVideo, claveMiniatura));
        }
    }

    @Transactional
    public void markAsFailed(UUID videoId) {
        Optional<Video> encontrado = videoRepository.findById(videoId);

        if (encontrado.isEmpty()) {
            log.info("El vídeo {} ya no existe; se descarta el mensaje de fallo de procesado", videoId);
            return;
        }

        Video video = encontrado.get();

        if (video.getStatus() != VideoStatus.PROCESSING) {
            log.info("El vídeo {} está en {}, no en PROCESSING; se ignora el fallo", videoId, video.getStatus());
            return;
        }

        video.markAsFailed();
        log.warn("Vídeo {} marcado como FAILED", videoId);
    }

    private String originalPendiente(UUID videoId) {
        Optional<Video> encontrado = videoRepository.findById(videoId);

        if (encontrado.isEmpty()) {
            log.info("El vídeo {} ya no existe; se descarta el mensaje de procesado", videoId);
            return null;
        }

        Video video = encontrado.get();

        if (video.getStatus() != VideoStatus.PROCESSING) {
            log.info("El vídeo {} está en {}, no en PROCESSING; se ignora el mensaje", videoId, video.getStatus());
            return null;
        }

        return video.getStorageKey();
    }

    private void marcarListo(UUID videoId, Duration duracion, String claveVideo, String claveMiniatura) {
        Optional<Video> encontrado = videoRepository.findById(videoId);

        if (encontrado.isEmpty()) {
            log.info("El vídeo {} se borró mientras se procesaba; se descartan sus ficheros generados", videoId);
            events.publishEvent(new StoredFolderDiscardedEvent(Video.folderFor(videoId)));
            return;
        }

        Video video = encontrado.get();

        if (video.getStatus() != VideoStatus.PROCESSING) {
            log.info("El vídeo {} está en {}, no en PROCESSING; no se marca como listo", videoId, video.getStatus());
            return;
        }

        video.markAsReady(duracion, claveVideo, claveMiniatura);
        log.info("Vídeo {} procesado y listo ({} ms)", videoId, duracion.toMillis());
    }
}