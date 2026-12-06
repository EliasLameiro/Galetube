package io.github.eliaslameiro.galetube.video.service;

import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoProcessingService {

    private final VideoRepository videoRepository;

    @Transactional
    public void process(UUID videoId) {
        Optional<Video> encontrado = videoRepository.findById(videoId);

        if (encontrado.isEmpty()) {
            log.info("El vídeo {} ya no existe; se descarta el mensaje de procesado", videoId);
            return;
        }

        Video video = encontrado.get();

        if (video.getStatus() != VideoStatus.PROCESSING) {
            log.info("El vídeo {} está en {}, no en PROCESSING; se ignora el mensaje", videoId, video.getStatus());
            return;
        }

        video.markAsReady();
        log.info("Vídeo {} procesado y listo", videoId);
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
            log.info("El vídeo {} está en {}, no en PROCESSING; se ignora el mensaje", videoId, video.getStatus());
            return;
        }

        video.markAsFailed();
        log.info("Vídeo {} marcado como FAILED", videoId);

    }
}
