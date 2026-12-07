package io.github.eliaslameiro.galetube.video.maintenance;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.shared.storage.StorageService;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VideoSweeperIntegrationTest {

    @Autowired
    private VideoSweeper sweeper;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<UUID> creados = new ArrayList<>();

    @AfterEach
    void limpiar() {
        creados.forEach(id -> {
            videoRepository.deleteById(id);
            storageService.deleteFolder(Video.folderFor(id));
        });
    }

    @Test
    void borraLaSubidaAbandonadaYSuCarpeta() throws Exception {
        UUID abandonado = videoSubiendo();
        subir(Video.keyFor(abandonado, "original"), ficheroCualquiera());
        envejecer(abandonado, 25);

        sweeper.borrarSubidasAbandonadas();

        assertThat(videoRepository.findById(abandonado)).isEmpty();
        assertThat(storageService.find(Video.keyFor(abandonado, "original"))).isEmpty();
    }

    @Test
    void noTocaUnaSubidaReciente() {
        UUID reciente = videoSubiendo();
        envejecer(reciente, 23);

        sweeper.borrarSubidasAbandonadas();

        assertThat(videoRepository.findById(reciente)).isPresent();
    }

    @Test
    void noBorraUnVideoListoAunqueSeaAntiguo() {
        UUID listo = videoSubiendo();
        Video video = videoRepository.findById(listo).orElseThrow();
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(2), Video.keyFor(listo, "720p.mp4"), Video.keyFor(listo, "thumbnail.jpg"));
        videoRepository.save(video);
        envejecer(listo, 48);

        sweeper.borrarSubidasAbandonadas();

        assertThat(videoRepository.findById(listo)).get()
                .extracting(Video::getStatus).isEqualTo(VideoStatus.READY);
    }

    @Test
    void republicaUnVideoAtascadoYElWorkerLoTermina() throws Exception {
        UUID atascado = videoProcesando();
        subir(Video.keyFor(atascado, "original"), muestra());
        envejecer(atascado, 4);

        sweeper.republicarAtascados();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(estado(atascado)).isEqualTo(VideoStatus.READY));
    }

    @Test
    void noRepublicaUnVideoQueTodaviaPuedeEstarProcesandose() {
        UUID procesando = videoProcesando();
        envejecer(procesando, 2);

        sweeper.republicarAtascados();

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(3)).untilAsserted(() ->
                assertThat(estado(procesando)).isEqualTo(VideoStatus.PROCESSING));
    }

    private UUID videoSubiendo() {
        Video video = videoRepository.save(new Video(UUID.randomUUID(), "Barrido", null, Visibility.PUBLIC));
        video.prepareUpload();
        UUID id = videoRepository.save(video).getId();
        creados.add(id);
        return id;
    }

    private UUID videoProcesando() {
        UUID id = videoSubiendo();
        Video video = videoRepository.findById(id).orElseThrow();
        video.markAsProcessing("video/mp4", 10L);
        videoRepository.save(video);
        return id;
    }

    private void envejecer(UUID videoId, int horas) {
        jdbcTemplate.update(
                "UPDATE videos SET updated_at = updated_at - INTERVAL ? HOUR WHERE id = UUID_TO_BIN(?)",
                horas, videoId.toString());
    }

    private VideoStatus estado(UUID videoId) {
        return videoRepository.findById(videoId).orElseThrow().getStatus();
    }

    private void subir(String clave, Path fichero) {
        storageService.upload(clave, fichero, "video/mp4");
    }

    private Path ficheroCualquiera() throws Exception {
        Path fichero = Files.createTempFile("galetube-", ".bin");
        Files.writeString(fichero, "subida a medias");
        fichero.toFile().deleteOnExit();
        return fichero;
    }

    private Path muestra() throws URISyntaxException {
        return Path.of(Objects.requireNonNull(getClass().getResource("/videos/muestra.mp4")).toURI());
    }
}
