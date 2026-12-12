package io.github.eliaslameiro.galetube.video.service.video;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.shared.storage.StorageService;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VideoDeletionIntegrationTest {

    @Autowired
    private VideoService videoService;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private final UUID duenoId = UUID.randomUUID();
    private final Requester dueno = new Requester(duenoId, Role.USER);

    private UUID videoId;
    private List<String> claves;

    @BeforeEach
    void unVideoListoConTodosSusFicheros() throws Exception {
        Video video = videoRepository.save(new Video(duenoId, "Para borrar", null, Visibility.PUBLIC));
        videoId = video.getId();
        String original = video.prepareUpload();
        String reproduccion = Video.keyFor(videoId, "720p.mp4");
        String miniatura = Video.keyFor(videoId, "thumbnail.jpg");
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(10), reproduccion, miniatura);
        videoRepository.save(video);

        claves = List.of(original, reproduccion, miniatura);
        Path fichero = Files.createTempFile("galetube-", ".bin");
        try {
            Files.writeString(fichero, "bytes de prueba");
            claves.forEach(clave -> storageService.upload(clave, fichero, "application/octet-stream"));
        } finally {
            Files.delete(fichero);
        }
    }

    @AfterEach
    void limpiar() {
        videoRepository.deleteById(videoId);
        storageService.deleteFolder(Video.folderFor(videoId));
    }

    @Test
    void trasElCommitSeBorranTodosLosFicherosDelVideo() {
        videoService.delete(videoId, dueno);

        assertThat(videoRepository.findById(videoId)).isEmpty();
        assertThat(claves).allSatisfy(clave -> assertThat(storageService.find(clave)).isEmpty());
    }

    @Test
    void siLaTransaccionHaceRollbackSeConservanTodosLosFicheros() {
        transactionTemplate.executeWithoutResult(status -> {
            videoService.delete(videoId, dueno);
            status.setRollbackOnly();
        });

        assertThat(videoRepository.findById(videoId)).isPresent();
        assertThat(claves).allSatisfy(clave -> assertThat(storageService.find(clave)).isPresent());
    }
}
