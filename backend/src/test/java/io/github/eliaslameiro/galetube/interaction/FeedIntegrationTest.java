package io.github.eliaslameiro.galetube.interaction;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.interaction.service.feed.FeedService;
import io.github.eliaslameiro.galetube.interaction.service.subscription.SubscriptionService;
import io.github.eliaslameiro.galetube.shared.security.JwtService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.user.domain.User;
import io.github.eliaslameiro.galetube.user.domain.UserRepository;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FeedIntegrationTest {

    private static final PageRequest RECIENTES = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));

    @Autowired
    private FeedService feedService;

    @Autowired
    private SubscriptionService subscriptionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private MockMvc mockMvc;

    private final List<UUID> usuarios = new ArrayList<>();
    private final List<UUID> videos = new ArrayList<>();

    private Requester ana;
    private UUID canalA;
    private UUID canalB;
    private UUID canalC;

    @BeforeEach
    void tresCanalesYAnaSuscritaADos() {
        ana = new Requester(usuario(), Role.USER);
        canalA = usuario();
        canalB = usuario();
        canalC = usuario();
        subscriptionService.subscribe(canalA, ana);
        subscriptionService.subscribe(canalB, ana);
    }

    @AfterEach
    void limpiar() {
        videos.forEach(videoRepository::deleteById);
        usuarios.forEach(id -> {
            jdbcTemplate.update("DELETE FROM subscriptions WHERE channel_id = UUID_TO_BIN(?) OR subscriber_id = UUID_TO_BIN(?)",
                    id.toString(), id.toString());
            jdbcTemplate.update("DELETE FROM channel_subscriber_counts WHERE channel_id = UUID_TO_BIN(?)", id.toString());
            userRepository.deleteById(id);
        });
    }

    @Test
    void muestraLosVideosPublicosYListosDeMisCanalesDelMasNuevoAlMasViejo() {
        UUID primero = videoListo(canalA, Visibility.PUBLIC);
        UUID segundo = videoListo(canalB, Visibility.PUBLIC);
        UUID tercero = videoListo(canalA, Visibility.PUBLIC);

        Page<VideoResponse> feed = feedService.feed(ana, RECIENTES);

        assertThat(feed.getContent()).extracting(VideoResponse::id).containsExactly(tercero, segundo, primero);
    }

    @Test
    void noMuestraCanalesALosQueNoEstoySuscritoNiVideosPrivadosNoListadosOSinProcesar() {
        UUID visible = videoListo(canalA, Visibility.PUBLIC);
        videoListo(canalC, Visibility.PUBLIC);
        videoListo(canalA, Visibility.PRIVATE);
        videoListo(canalA, Visibility.UNLISTED);
        videoSubiendo(canalB);

        Page<VideoResponse> feed = feedService.feed(ana, RECIENTES);

        assertThat(feed.getContent()).extracting(VideoResponse::id).containsExactly(visible);
    }

    @Test
    void sinSuscripcionesElFeedEstaVacio() {
        Requester nuevo = new Requester(usuario(), Role.USER);
        videoListo(canalA, Visibility.PUBLIC);

        assertThat(feedService.feed(nuevo, RECIENTES)).isEmpty();
    }

    @Test
    void elFeedSePagina() {
        videoListo(canalA, Visibility.PUBLIC);
        videoListo(canalA, Visibility.PUBLIC);
        videoListo(canalB, Visibility.PUBLIC);

        Page<VideoResponse> primeraPagina = feedService.feed(ana, PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "id")));

        assertThat(primeraPagina.getContent()).hasSize(2);
        assertThat(primeraPagina.getTotalElements()).isEqualTo(3);
        assertThat(primeraPagina.getTotalPages()).isEqualTo(2);
    }

    @Test
    void elFeedExigeTokenYDevuelveLaPagina() throws Exception {
        videoListo(canalA, Visibility.PUBLIC);

        mockMvc.perform(get("/api/feed"))
                .andExpect(status().isUnauthorized());

        String token = jwtService.generateToken(ana.id().toString(), Map.of("role", "USER"));
        mockMvc.perform(get("/api/feed").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].author.id").value(canalA.toString()));
    }

    private UUID usuario() {
        String nombre = "u" + UUID.randomUUID().toString().substring(0, 8);
        UUID id = userRepository.save(new User(nombre, nombre + "@ejemplo.com", "hash")).getId();
        usuarios.add(id);
        return id;
    }

    private UUID videoListo(UUID canal, Visibility visibility) {
        Video video = videoRepository.save(new Video(canal, "Del feed", null, visibility));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(2), Video.keyFor(video.getId(), "720p.mp4"), Video.keyFor(video.getId(), "thumbnail.jpg"));
        UUID id = videoRepository.save(video).getId();
        videos.add(id);
        return id;
    }

    private void videoSubiendo(UUID canal) {
        Video video = videoRepository.save(new Video(canal, "Sin subir", null, Visibility.PUBLIC));
        video.prepareUpload();
        videos.add(videoRepository.save(video).getId());
    }
}
