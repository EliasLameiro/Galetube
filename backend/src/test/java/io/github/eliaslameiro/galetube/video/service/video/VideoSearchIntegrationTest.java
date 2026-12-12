package io.github.eliaslameiro.galetube.video.service.video;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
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
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class VideoSearchIntegrationTest {

    private static final PageRequest PRIMERA_PAGINA = PageRequest.of(0, 20);

    @Autowired
    private VideoService videoService;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private MockMvc mockMvc;

    private final UUID dueno = UUID.randomUUID();
    private final List<UUID> videos = new ArrayList<>();

    private String gatos;
    private String perros;

    @BeforeEach
    void palabrasUnicasParaEsteTest() {
        gatos = palabraUnica("gatos");
        perros = palabraUnica("perros");
    }

    @AfterEach
    void limpiar() {
        videos.forEach(videoRepository::deleteById);
    }

    @Test
    void encuentraPorTituloYPorDescripcion() {
        UUID porTitulo = video("Mis " + gatos + " jugando", null, Visibility.PUBLIC);
        UUID porDescripcion = video("Tarde en casa", "Salen mis " + gatos, Visibility.PUBLIC);
        video("Otra cosa", "Nada que ver", Visibility.PUBLIC);

        assertThat(ids(buscar(gatos))).containsExactlyInAnyOrder(porTitulo, porDescripcion);
    }

    @Test
    void ignoraMayusculasYAcentos() {
        UUID video = video("Vídeo de " + gatos, null, Visibility.PUBLIC);

        assertThat(ids(buscar(gatos.toUpperCase()))).containsExactly(video);
        assertThat(ids(buscar("video " + gatos))).containsExactly(video);
    }

    @Test
    void buscaPorElPrincipioDeLaPalabra() {
        UUID video = video("Mis " + gatos, null, Visibility.PUBLIC);

        assertThat(ids(buscar(gatos.substring(0, gatos.length() - 2)))).containsExactly(video);
    }

    @Test
    void exigeQueEstenTodasLasPalabras() {
        UUID ambos = video(gatos + " contra " + perros, null, Visibility.PUBLIC);
        video("Solo " + gatos, null, Visibility.PUBLIC);
        video("Solo " + perros, null, Visibility.PUBLIC);

        assertThat(ids(buscar(gatos + " " + perros))).containsExactly(ambos);
    }

    @Test
    void lasPalabrasQueMySqlNoIndexaNoImpidenEncontrarElVideo() {
        UUID receta = video("La receta de " + gatos, null, Visibility.PUBLIC);
        UUID ingles = video("The making of " + perros, null, Visibility.PUBLIC);

        assertThat(ids(buscar("la receta de " + gatos))).containsExactly(receta);
        assertThat(ids(buscar("The making of " + perros))).containsExactly(ingles);
        assertThat(ids(buscar("la tortilla de " + gatos))).isEmpty();
    }

    @Test
    void soloEncuentraVideosPublicosYListos() {
        UUID publico = video("Público " + gatos, null, Visibility.PUBLIC);
        video("Privado " + gatos, null, Visibility.PRIVATE);
        video("No listado " + gatos, null, Visibility.UNLISTED);
        videoSinProcesar("Subiendo " + gatos);

        assertThat(ids(buscar(gatos))).containsExactly(publico);
    }

    @Test
    void losCaracteresEspecialesNoRompenLaBusqueda() {
        UUID video = video("Mis " + gatos, null, Visibility.PUBLIC);

        assertThat(ids(buscar("\"(" + gatos + ")\" -+~*@<>"))).containsExactly(video);
        assertThat(buscar("+-*()\"~@<>")).isEmpty();
    }

    @Test
    void laBusquedaSePagina() {
        video(gatos + " uno", null, Visibility.PUBLIC);
        video(gatos + " dos", null, Visibility.PUBLIC);
        video(gatos + " tres", null, Visibility.PUBLIC);

        Page<VideoResponse> pagina = videoService.search(gatos, PageRequest.of(0, 2));

        assertThat(pagina.getContent()).hasSize(2);
        assertThat(pagina.getTotalElements()).isEqualTo(3);
    }

    @Test
    void laApiEsPublicaYValidaLaConsulta() throws Exception {
        video("Mis " + gatos, null, Visibility.PUBLIC);

        mockMvc.perform(get("/api/videos/search").param("q", gatos))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Mis " + gatos));

        mockMvc.perform(get("/api/videos/search"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/videos/search").param("q", "a".repeat(101)))
                .andExpect(status().isBadRequest());
    }

    private Page<VideoResponse> buscar(String consulta) {
        return videoService.search(consulta, PRIMERA_PAGINA);
    }

    private List<UUID> ids(Page<VideoResponse> pagina) {
        return pagina.getContent().stream().map(VideoResponse::id).toList();
    }

    private UUID video(String titulo, String descripcion, Visibility visibility) {
        Video video = videoRepository.save(new Video(dueno, titulo, descripcion, visibility));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(2), Video.keyFor(video.getId(), "720p.mp4"), Video.keyFor(video.getId(), "thumbnail.jpg"));
        UUID id = videoRepository.save(video).getId();
        videos.add(id);
        return id;
    }

    private void videoSinProcesar(String titulo) {
        Video video = videoRepository.save(new Video(dueno, titulo, null, Visibility.PUBLIC));
        video.prepareUpload();
        videos.add(videoRepository.save(video).getId());
    }

    private static String palabraUnica(String base) {
        StringBuilder palabra = new StringBuilder(base);
        ThreadLocalRandom.current().ints(8, 'a', 'z' + 1).forEach(letra -> palabra.append((char) letra));
        return palabra.toString();
    }
}
