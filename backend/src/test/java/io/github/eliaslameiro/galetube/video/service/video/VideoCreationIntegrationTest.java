package io.github.eliaslameiro.galetube.video.service.video;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.dto.video.CreateVideoRequest;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VideoCreationIntegrationTest {

    @Autowired
    private VideoService videoService;

    @Autowired
    private VideoRepository videoRepository;

    private UUID videoId;

    @AfterEach
    void limpiar() {
        if (videoId != null) {
            videoRepository.deleteById(videoId);
        }
    }

    @Test
    void laRespuestaDeCrearUnVideoIncluyeLasFechas() {
        Requester dueno = new Requester(UUID.randomUUID(), Role.USER);

        VideoResponse video = videoService.create(dueno,
                new CreateVideoRequest("Con fechas", null, Visibility.PUBLIC, "video/mp4", 1_000L)).video();
        videoId = video.id();

        assertThat(video.createdAt()).isNotNull();
        assertThat(video.updatedAt()).isNotNull();
    }
}
