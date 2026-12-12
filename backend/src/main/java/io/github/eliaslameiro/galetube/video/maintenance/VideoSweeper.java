package io.github.eliaslameiro.galetube.video.maintenance;

import io.github.eliaslameiro.galetube.shared.storage.StorageService;
import io.github.eliaslameiro.galetube.shared.storage.StoredFolderDiscardedEvent;
import io.github.eliaslameiro.galetube.video.config.maintenance.SweepProperties;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.event.VideoDeletedEvent;
import io.github.eliaslameiro.galetube.video.messaging.VideoUploadedPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class VideoSweeper {

    private final VideoRepository videoRepository;
    private final VideoUploadedPublisher publisher;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher events;
    private final StorageService storageService;
    private final SweepProperties properties;
    private final Clock clock;

    private static final int LOTE_DE_CARPETAS = 500;

    @Scheduled(cron = "${galetube.video.sweep.cron}")
    @SchedulerLock(name = "videoSweeper", lockAtMostFor = "PT14M", lockAtLeastFor = "PT1M")
    public void sweep() {
        republicarAtascados();
        borrarSubidasAbandonadas();
        borrarCarpetasHuerfanas();
    }

    public void republicarAtascados() {
        Instant limite = clock.instant().minus(properties.stuckProcessingAfter());

        for (Video video : videoRepository.findTop100ByStatusAndUpdatedAtBefore(VideoStatus.PROCESSING, limite)) {
            log.warn("El vídeo {} lleva en PROCESSING desde {}; se vuelve a publicar", video.getId(), video.getUpdatedAt());
            publisher.publish(video.getId());
        }
    }

    public void borrarSubidasAbandonadas() {
        Instant limite = clock.instant().minus(properties.abandonedUploadAfter());

        for (Video video : videoRepository.findTop100ByStatusAndUpdatedAtBefore(VideoStatus.UPLOADING, limite)) {
            try {
                transactionTemplate.executeWithoutResult(status -> borrarSiSigueAbandonado(video.getId(), limite));
            } catch (RuntimeException e) {
                log.warn("No se pudo borrar la subida abandonada del vídeo {}", video.getId(), e);
            }
        }
    }

    private void borrarSiSigueAbandonado(UUID videoId, Instant limite) {
        videoRepository.findById(videoId)
                .filter(video -> video.getStatus() == VideoStatus.UPLOADING)
                .filter(video -> video.getUpdatedAt().isBefore(limite))
                .ifPresent(video -> {
                    videoRepository.delete(video);
                    events.publishEvent(new StoredFolderDiscardedEvent(Video.folderFor(videoId)));
                    events.publishEvent(new VideoDeletedEvent(videoId));
                    log.info("Borrada la subida abandonada del vídeo {}", videoId);
                });
    }

    public void borrarCarpetasHuerfanas() {
        Map<UUID, String> carpetas = storageService.listFolders(Video.FOLDERS_ROOT).stream()
                .flatMap(carpeta -> Video.idFromFolder(carpeta).stream())
                .collect(Collectors.toMap(Function.identity(), Video::folderFor));

        List<UUID> ids = List.copyOf(carpetas.keySet());
        for (int desde = 0; desde < ids.size(); desde += LOTE_DE_CARPETAS) {
            List<UUID> lote = ids.subList(desde, Math.min(desde + LOTE_DE_CARPETAS, ids.size()));
            Set<UUID> existentes = videoRepository.findExistingIds(lote);
            lote.stream()
                    .filter(id -> !existentes.contains(id))
                    .forEach(id -> borrarCarpeta(carpetas.get(id)));
        }
    }

    private void borrarCarpeta(String carpeta) {
        try {
            storageService.deleteFolder(carpeta);
            log.info("Borrada la carpeta huérfana {}", carpeta);
        } catch (RuntimeException e) {
            log.warn("No se pudo borrar la carpeta huérfana {}", carpeta, e);
        }
    }
}
