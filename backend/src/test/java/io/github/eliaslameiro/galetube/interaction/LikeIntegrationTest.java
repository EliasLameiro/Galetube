package io.github.eliaslameiro.galetube.interaction;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.interaction.dto.like.LikeStatusResponse;
import io.github.eliaslameiro.galetube.interaction.service.like.LikeService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.exception.video.VideoNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LikeIntegrationTest {

    @Autowired
    private LikeService likeService;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    private final Requester ana = new Requester(UUID.randomUUID(), Role.USER);
    private final Requester luis = new Requester(UUID.randomUUID(), Role.USER);

    private final List<UUID> videos = new ArrayList<>();
    private UUID videoId;

    @BeforeEach
    void unVideoPublico() {
        videoId = videoListo(UUID.randomUUID(), Visibility.PUBLIC);
    }

    @AfterEach
    void limpiar() {
        videos.forEach(id -> {
            jdbcTemplate.update("DELETE FROM video_likes WHERE video_id = UUID_TO_BIN(?)", id.toString());
            jdbcTemplate.update("DELETE FROM video_like_counts WHERE video_id = UUID_TO_BIN(?)", id.toString());
            videoRepository.deleteById(id);
        });
    }

    @Test
    void darLikeDosVecesSoloCuentaUno() {
        likeService.like(videoId, ana);
        LikeStatusResponse respuesta = likeService.like(videoId, ana);

        assertThat(respuesta).isEqualTo(new LikeStatusResponse(1, true));
    }

    @Test
    void cadaUsuarioSumaSuLike() {
        likeService.like(videoId, ana);
        LikeStatusResponse respuesta = likeService.like(videoId, luis);

        assertThat(respuesta.likeCount()).isEqualTo(2);
    }

    @Test
    void quitarElLikeRestaYRepetirloNoBajaDeCero() {
        likeService.like(videoId, ana);

        assertThat(likeService.unlike(videoId, ana)).isEqualTo(new LikeStatusResponse(0, false));
        assertThat(likeService.unlike(videoId, ana)).isEqualTo(new LikeStatusResponse(0, false));
    }

    @Test
    void elEstadoIndicaSiYoLeDiLike() {
        likeService.like(videoId, ana);

        assertThat(likeService.status(videoId, ana)).isEqualTo(new LikeStatusResponse(1, true));
        assertThat(likeService.status(videoId, luis)).isEqualTo(new LikeStatusResponse(1, false));
        assertThat(likeService.status(videoId, null)).isEqualTo(new LikeStatusResponse(1, false));
    }

    @Test
    void noSePuedeDarLikeAUnVideoPrivadoAjeno() {
        UUID privado = videoListo(UUID.randomUUID(), Visibility.PRIVATE);

        assertThatThrownBy(() -> likeService.like(privado, ana)).isInstanceOf(VideoNotFoundException.class);
    }

    @Test
    void muchosLikesALaVezDelMismoUsuarioCuentanUno() throws Exception {
        enParalelo(20, () -> ana);

        assertThat(likeService.status(videoId, ana)).isEqualTo(new LikeStatusResponse(1, true));
    }

    @Test
    void muchosUsuariosALaVezCuentanTodos() throws Exception {
        enParalelo(20, () -> new Requester(UUID.randomUUID(), Role.USER));

        assertThat(likeService.status(videoId, null).likeCount()).isEqualTo(20);
    }

    @Test
    void verLosLikesEsPublicoPeroDarlosExigeToken() throws Exception {
        mockMvc.perform(get("/api/videos/{id}/likes", videoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(0))
                .andExpect(jsonPath("$.likedByMe").value(false));

        mockMvc.perform(put("/api/videos/{id}/like", videoId))
                .andExpect(status().isUnauthorized());
    }

    private UUID videoListo(UUID ownerId, Visibility visibility) {
        Video video = videoRepository.save(new Video(ownerId, "Para likes", null, visibility));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(2), Video.keyFor(video.getId(), "720p.mp4"), Video.keyFor(video.getId(), "thumbnail.jpg"));
        UUID id = videoRepository.save(video).getId();
        videos.add(id);
        return id;
    }

    private void enParalelo(int veces, Supplier<Requester> quien) throws Exception {
        List<Callable<LikeStatusResponse>> tareas = IntStream.range(0, veces)
                .<Callable<LikeStatusResponse>>mapToObj(i -> () -> likeService.like(videoId, quien.get()))
                .toList();

        try (ExecutorService hilos = Executors.newFixedThreadPool(veces)) {
            for (var resultado : hilos.invokeAll(tareas)) {
                resultado.get();
            }
        }
    }
}
