package io.github.eliaslameiro.galetube.video.web.channel;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.user.domain.User;
import io.github.eliaslameiro.galetube.user.domain.UserRepository;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ChannelIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    private final List<UUID> videos = new ArrayList<>();

    private User canal;
    private User otroCanal;

    @BeforeEach
    void dosCanales() {
        canal = usuario();
        otroCanal = usuario();
    }

    @AfterEach
    void limpiar() {
        videoRepository.deleteAllById(videos);
        userRepository.deleteAll(List.of(canal, otroCanal));
    }

    @Test
    void elCanalEsPublicoYNoEnsenaElCorreo() throws Exception {
        mockMvc.perform(get("/api/channels/{id}", canal.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(canal.getId().toString()))
                .andExpect(jsonPath("$.username").value(canal.getUsername()))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void listaSoloLosVideosPublicosYListosDeEseCanalDelMasNuevoAlMasViejo() throws Exception {
        UUID primero = videoListo(canal, Visibility.PUBLIC);
        UUID segundo = videoListo(canal, Visibility.PUBLIC);
        videoListo(canal, Visibility.PRIVATE);
        videoListo(canal, Visibility.UNLISTED);
        videoListo(otroCanal, Visibility.PUBLIC);
        videoSinSubir(canal);

        mockMvc.perform(get("/api/channels/{id}/videos", canal.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(segundo.toString(), primero.toString())))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void unCanalSinVideosDevuelveUnaPaginaVacia() throws Exception {
        mockMvc.perform(get("/api/channels/{id}/videos", canal.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void unCanalQueNoExisteDevuelve404() throws Exception {
        UUID inexistente = UUID.randomUUID();

        mockMvc.perform(get("/api/channels/{id}", inexistente))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/channels/{id}/videos", inexistente))
                .andExpect(status().isNotFound());
    }

    private User usuario() {
        String nombre = "u" + UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(nombre, nombre + "@ejemplo.com", "hash"));
    }

    private UUID videoListo(User autor, Visibility visibility) {
        Video video = videoRepository.save(new Video(autor.getId(), "Del canal", null, visibility));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(2), Video.keyFor(video.getId(), "720p.mp4"),
                Video.keyFor(video.getId(), "thumbnail.jpg"));
        videos.add(videoRepository.save(video).getId());
        return video.getId();
    }

    private void videoSinSubir(User autor) {
        videos.add(videoRepository.save(new Video(autor.getId(), "Sin subir", null, Visibility.PUBLIC)).getId());
    }
}
