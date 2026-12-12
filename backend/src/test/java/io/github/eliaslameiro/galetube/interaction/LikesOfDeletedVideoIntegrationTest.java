package io.github.eliaslameiro.galetube.interaction;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.interaction.service.like.LikeService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.maintenance.VideoSweeper;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class LikesOfDeletedVideoIntegrationTest {

    @Autowired
    private VideoService videoService;

    @Autowired
    private LikeService likeService;

    @Autowired
    private VideoSweeper sweeper;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final Requester dueno = new Requester(UUID.randomUUID(), Role.USER);

    private UUID videoId;

    @BeforeEach
    void unVideoConDosLikes() {
        Video video = videoRepository.save(new Video(dueno.id(), "Con likes", null, Visibility.PUBLIC));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(2), Video.keyFor(video.getId(), "720p.mp4"), Video.keyFor(video.getId(), "thumbnail.jpg"));
        videoId = videoRepository.save(video).getId();

        likeService.like(videoId, new Requester(UUID.randomUUID(), Role.USER));
        likeService.like(videoId, new Requester(UUID.randomUUID(), Role.USER));
    }

    @AfterEach
    void limpiar() {
        jdbcTemplate.update("DELETE FROM video_likes WHERE video_id = UUID_TO_BIN(?)", videoId.toString());
        jdbcTemplate.update("DELETE FROM video_like_counts WHERE video_id = UUID_TO_BIN(?)", videoId.toString());
        videoRepository.findById(videoId).ifPresent(videoRepository::delete);
    }

    @Test
    void alBorrarElVideoSeBorranSusLikesYSuContador() {
        videoService.delete(videoId, dueno);

        assertThat(likes()).isZero();
        assertThat(contadores()).isZero();
    }

    @Test
    void siElBorradoHaceRollbackLosLikesSeConservan() {
        transactionTemplate.executeWithoutResult(status -> {
            videoService.delete(videoId, dueno);
            status.setRollbackOnly();
        });

        assertThat(videoRepository.findById(videoId)).isPresent();
        assertThat(likes()).isEqualTo(2);
        assertThat(contadores()).isEqualTo(1);
    }

    @Test
    void elBarridoTambienBorraLosLikesDeUnaSubidaAbandonada() {
        Video subida = videoRepository.save(new Video(dueno.id(), "Abandonada", null, Visibility.PUBLIC));
        subida.prepareUpload();
        UUID abandonada = videoRepository.save(subida).getId();
        likeService.like(abandonada, dueno);
        jdbcTemplate.update("UPDATE videos SET updated_at = updated_at - INTERVAL 25 HOUR WHERE id = UUID_TO_BIN(?)",
                abandonada.toString());

        sweeper.borrarSubidasAbandonadas();

        assertThat(videoRepository.findById(abandonada)).isEmpty();
        assertThat(likesDe(abandonada)).isZero();
        assertThat(likes()).isEqualTo(2);
    }

    private int likes() {
        return likesDe(videoId);
    }

    private int likesDe(UUID id) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM video_likes WHERE video_id = UUID_TO_BIN(?)", Integer.class, id.toString());
    }

    private int contadores() {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM video_like_counts WHERE video_id = UUID_TO_BIN(?)", Integer.class, videoId.toString());
    }
}
