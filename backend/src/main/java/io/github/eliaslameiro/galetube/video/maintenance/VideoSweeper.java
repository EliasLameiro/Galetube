package io.github.eliaslameiro.galetube.video.maintenance;

import io.github.eliaslameiro.galetube.shared.storage.StoredFolderDiscardedEvent;
import io.github.eliaslameiro.galetube.video.config.SweepProperties;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.messaging.VideoUploadedPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class VideoSweeper {

    private final VideoRepository videoRepository;
    private final VideoUploadedPublisher publisher;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher events;
    private final SweepProperties properties;
    private final Clock clock;

    @Scheduled(cron = "${galetube.video.sweep.cron}")
    public void sweep() {
        republicarAtascados();
        borrarSubidasAbandonadas();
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
                    log.info("Borrada la subida abandonada del vídeo {}", videoId);
                });
    }
}
