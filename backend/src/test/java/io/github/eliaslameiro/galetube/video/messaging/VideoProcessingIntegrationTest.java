package io.github.eliaslameiro.galetube.video.messaging;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.shared.storage.StorageService;
import io.github.eliaslameiro.galetube.shared.storage.StoredObject;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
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

    @Autowired
    private StorageService storageService;

    @Autowired
    private AmqpAdmin amqpAdmin;

    @Autowired
    private VideoService videoService;

    private final HttpClient http = HttpClient.newHttpClient();

    private UUID videoId;

    @BeforeEach
    void unVideoProcesandose() {
        amqpAdmin.purgeQueue(VideoMessagingConfig.PROCESSING_DLQ, false);

        Video video = videoRepository.save(new Video(UUID.randomUUID(), "Para procesar", null, Visibility.PUBLIC));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 1_000L);
        videoId = videoRepository.save(video).getId();
    }

    @AfterEach
    void limpiar() {
        videoRepository.deleteById(videoId);
        storageService.deleteFolder(Video.folderFor(videoId));
    }

    @Test
    void elWorkerTranscodificaElVideoSubeLosResultadosYLoDejaListo() throws Exception {
        subirOriginal(muestra());

        publicarTrasCommit();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(video().getStatus()).isEqualTo(VideoStatus.READY));

        Video listo = video();
        assertThat(listo.getDurationMs()).isEqualTo(2_000L);
        assertThat(listo.getPlaybackKey()).isEqualTo(Video.keyFor(videoId, "video.mp4"));
        assertThat(listo.getThumbnailKey()).isEqualTo(Video.keyFor(videoId, "thumbnail.jpg"));
        assertThat(storageService.find(listo.getPlaybackKey()))
                .get().extracting(StoredObject::contentType).isEqualTo("video/mp4");
        assertThat(storageService.find(listo.getThumbnailKey()))
                .get().extracting(StoredObject::contentType).isEqualTo("image/jpeg");
    }

    @Test
    void laApiDevuelveUrlsFirmadasConLasQueSePuedeVerElVideoATrozos() throws Exception {
        subirOriginal(muestra());
        publicarTrasCommit();
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(video().getStatus()).isEqualTo(VideoStatus.READY));
        long tamano = storageService.find(Video.keyFor(videoId, "video.mp4")).orElseThrow().sizeBytes();

        VideoResponse respuesta = videoService.getById(videoId, null);

        assertThat(respuesta.durationMs()).isEqualTo(2_000L);

        HttpResponse<byte[]> miniatura = http.send(
                HttpRequest.newBuilder(respuesta.thumbnailUrl()).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertThat(miniatura.statusCode()).isEqualTo(200);
        assertThat(miniatura.headers().firstValue("Content-Type")).hasValue("image/jpeg");

        HttpResponse<byte[]> trozo = http.send(
                HttpRequest.newBuilder(respuesta.playbackUrl()).header("Range", "bytes=100-199").build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(trozo.statusCode()).isEqualTo(206);
        assertThat(trozo.headers().firstValue("Content-Range")).hasValue("bytes 100-199/" + tamano);
        assertThat(trozo.body()).hasSize(100);
    }

    @Test
    void siElFicheroNoEsUnVideoTrasLosReintentosQuedaFallidoYElMensajeEnLaDlq() throws Exception {
        Path falso = Files.createTempFile("falso-", ".mp4");
        Files.writeString(falso, "esto no es un video");
        try {
            subirOriginal(falso);
        } finally {
            Files.delete(falso);
        }

        publicarTrasCommit();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(video().getStatus()).isEqualTo(VideoStatus.FAILED));
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(mensajesEnLaDlq()).isEqualTo(1L));
        assertThat(video().getPlaybackKey()).isNull();
    }

    @Test
    void siLaTransaccionHaceRollbackElVideoSigueProcesandose() {
        transactionTemplate.executeWithoutResult(status -> {
            events.publishEvent(new VideoUploadedEvent(videoId));
            status.setRollbackOnly();
        });

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(3)).untilAsserted(() ->
                assertThat(video().getStatus()).isEqualTo(VideoStatus.PROCESSING));
    }

    private void subirOriginal(Path fichero) {
        storageService.upload(Video.keyFor(videoId, "original"), fichero, "video/mp4");
    }

    private void publicarTrasCommit() {
        transactionTemplate.executeWithoutResult(status ->
                events.publishEvent(new VideoUploadedEvent(videoId)));
    }

    private Video video() {
        return videoRepository.findById(videoId).orElseThrow();
    }

    private long mensajesEnLaDlq() {
        QueueInformation info = amqpAdmin.getQueueInfo(VideoMessagingConfig.PROCESSING_DLQ);
        return info == null ? 0 : info.getMessageCount();
    }

    private Path muestra() throws URISyntaxException {
        return Path.of(Objects.requireNonNull(getClass().getResource("/videos/muestra.mp4")).toURI());
    }
}
