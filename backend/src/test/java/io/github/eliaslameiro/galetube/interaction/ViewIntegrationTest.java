package io.github.eliaslameiro.galetube.interaction;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.interaction.dto.view.ViewCountResponse;
import io.github.eliaslameiro.galetube.interaction.maintenance.DailyViewCleaner;
import io.github.eliaslameiro.galetube.interaction.service.view.ViewService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import io.github.eliaslameiro.galetube.video.exception.video.VideoNotFoundException;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ViewIntegrationTest {

    @Autowired
    private ViewService viewService;

    @Autowired
    private VideoService videoService;

    @Autowired
    private DailyViewCleaner cleaner;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    private final Requester dueno = new Requester(UUID.randomUUID(), Role.USER);
    private final Requester ana = new Requester(UUID.randomUUID(), Role.USER);
    private final Requester luis = new Requester(UUID.randomUUID(), Role.USER);
    private final List<UUID> videos = new ArrayList<>();

    private UUID videoId;

    @BeforeEach
    void unVideoPublico() {
        videoId = video(Visibility.PUBLIC);
    }

    @AfterEach
    void limpiar() {
        videos.forEach(id -> {
            jdbcTemplate.update("DELETE FROM daily_views WHERE video_id = UUID_TO_BIN(?)", id.toString());
            jdbcTemplate.update("DELETE FROM video_view_counts WHERE video_id = UUID_TO_BIN(?)", id.toString());
            videoRepository.findById(id).ifPresent(videoRepository::delete);
        });
    }

    @Test
    void laMismaPersonaSoloCuentaUnaVezAlDia() {
        viewService.registerView(videoId, ana, "10.0.0.1");

        assertThat(viewService.registerView(videoId, ana, "10.0.0.2")).isEqualTo(new ViewCountResponse(1));
    }

    @Test
    void cadaUsuarioSumaSuVisita() {
        viewService.registerView(videoId, ana, "10.0.0.1");

        assertThat(viewService.registerView(videoId, luis, "10.0.0.1").viewCount()).isEqualTo(2);
    }

    @Test
    void losAnonimosSeDistinguenPorSuIp() {
        viewService.registerView(videoId, null, "10.0.0.1");
        viewService.registerView(videoId, null, "10.0.0.1");

        assertThat(viewService.registerView(videoId, null, "10.0.0.2").viewCount()).isEqualTo(2);
    }

    @Test
    void alDiaSiguienteLaMismaPersonaVuelveAContar() {
        viewService.registerView(videoId, ana, "10.0.0.1");
        pasarAlDiaSiguiente();

        assertThat(viewService.registerView(videoId, ana, "10.0.0.1").viewCount()).isEqualTo(2);
        assertThat(viewService.registerView(videoId, ana, "10.0.0.1").viewCount()).isEqualTo(2);
    }

    @Test
    void noSePuedeVerNiContarUnVideoPrivadoAjeno() {
        UUID privado = video(Visibility.PRIVATE);

        assertThatThrownBy(() -> viewService.registerView(privado, ana, "10.0.0.1"))
                .isInstanceOf(VideoNotFoundException.class);
        assertThat(viewService.registerView(privado, dueno, "10.0.0.1").viewCount()).isEqualTo(1);
    }

    @Test
    void muchasVisitasALaVezDeLaMismaPersonaCuentanUna() throws Exception {
        assertThat(aLaVez(IntStream.range(0, 20).mapToObj(i -> ana).toList())).isEqualTo(1);
    }

    @Test
    void muchasVisitasALaVezDePersonasDistintasCuentanTodas() throws Exception {
        List<Requester> espectadores = IntStream.range(0, 20)
                .mapToObj(i -> new Requester(UUID.randomUUID(), Role.USER))
                .toList();

        assertThat(aLaVez(espectadores)).isEqualTo(20);
    }

    @Test
    void laLimpiezaBorraLasVisitasDeDiasAnterioresYConservaElContador() {
        UUID otro = video(Visibility.PUBLIC);
        viewService.registerView(videoId, ana, "10.0.0.1");
        pasarAlDiaSiguiente();
        viewService.registerView(otro, ana, "10.0.0.1");
        jdbcTemplate.update("UPDATE shedlock SET lock_until = UTC_TIMESTAMP(3) - INTERVAL 1 SECOND");

        cleaner.clean();

        assertThat(visitasRecientes(videoId)).isZero();
        assertThat(visitasRecientes(otro)).isEqualTo(1);
        assertThat(viewService.count(videoId, null).viewCount()).isEqualTo(1);
    }

    @Test
    void alBorrarElVideoSeBorranSusVisitas() {
        viewService.registerView(videoId, ana, "10.0.0.1");

        videoService.delete(videoId, dueno);

        assertThat(visitasRecientes(videoId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM video_view_counts WHERE video_id = UUID_TO_BIN(?)",
                Integer.class, videoId.toString())).isZero();
    }

    @Test
    void losListadosYElDetalleIncluyenLasVisitas() {
        UUID sinVisitas = video(Visibility.PUBLIC);
        viewService.registerView(videoId, ana, "10.0.0.1");
        viewService.registerView(videoId, luis, "10.0.0.1");

        assertThat(videoService.listPublicByOwners(List.of(dueno.id()), PageRequest.of(0, 10)))
                .extracting(VideoResponse::id, VideoResponse::viewCount)
                .containsExactlyInAnyOrder(tuple(videoId, 2L), tuple(sinVisitas, 0L));
        assertThat(videoService.listMine(dueno.id(), PageRequest.of(0, 10)))
                .extracting(VideoResponse::id, VideoResponse::viewCount)
                .containsExactlyInAnyOrder(tuple(videoId, 2L), tuple(sinVisitas, 0L));
        assertThat(videoService.getById(videoId, null).viewCount()).isEqualTo(2);
    }

    @Test
    void registrarYConsultarVisitasEsPublico() throws Exception {
        mockMvc.perform(post("/api/videos/{id}/views", videoId)
                        .with(peticion -> {
                            peticion.setRemoteAddr("10.0.0.7");
                            return peticion;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewCount").value(1));

        mockMvc.perform(get("/api/videos/{id}/views", videoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewCount").value(1));

        mockMvc.perform(post("/api/videos/{id}/views", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    private long aLaVez(List<Requester> espectadores) throws Exception {
        List<Callable<ViewCountResponse>> tareas = espectadores.stream()
                .<Callable<ViewCountResponse>>map(quien -> () -> viewService.registerView(videoId, quien, "10.0.0.1"))
                .toList();

        try (ExecutorService hilos = Executors.newFixedThreadPool(tareas.size())) {
            for (var resultado : hilos.invokeAll(tareas)) {
                resultado.get();
            }
        }

        return viewService.count(videoId, null).viewCount();
    }

    private void pasarAlDiaSiguiente() {
        jdbcTemplate.update("UPDATE daily_views SET view_date = view_date - INTERVAL 1 DAY WHERE video_id = UUID_TO_BIN(?)",
                videoId.toString());
    }

    private int visitasRecientes(UUID id) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM daily_views WHERE video_id = UUID_TO_BIN(?)",
                Integer.class, id.toString());
    }

    private UUID video(Visibility visibility) {
        Video video = videoRepository.save(new Video(dueno.id(), "Con visitas", null, visibility));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(2), Video.keyFor(video.getId(), "720p.mp4"), Video.keyFor(video.getId(), "thumbnail.jpg"));
        UUID id = videoRepository.save(video).getId();
        videos.add(id);
        return id;
    }
}
