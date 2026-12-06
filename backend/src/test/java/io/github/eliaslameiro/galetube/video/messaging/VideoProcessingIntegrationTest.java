package io.github.eliaslameiro.galetube.video.messaging;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VideoProcessingIntegrationTest {

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private VideoRepository videoRepository;

    private UUID videoId;

    @BeforeEach
    void unVideoProcesandose() {
        Video video = videoRepository.save(new Video(UUID.randomUUID(), "Para procesar", null, Visibility.PUBLIC));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 1_000L);
        videoId = videoRepository.save(video).getId();
    }

    @AfterEach
    void limpiar() {
        videoRepository.deleteById(videoId);
    }

    @Test
    void trasElCommitElWorkerDejaElVideoListo() {
        transactionTemplate.executeWithoutResult(status ->
                events.publishEvent(new VideoUploadedEvent(videoId)));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(estado()).isEqualTo(VideoStatus.READY));
    }

    @Test
    void siLaTransaccionHaceRollbackElVideoSigueProcesandose() {
        transactionTemplate.executeWithoutResult(status -> {
            events.publishEvent(new VideoUploadedEvent(videoId));
            status.setRollbackOnly();
        });

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(3)).untilAsserted(() ->
                assertThat(estado()).isEqualTo(VideoStatus.PROCESSING));
    }

    private VideoStatus estado() {
        return videoRepository.findById(videoId).orElseThrow().getStatus();
    }
}
