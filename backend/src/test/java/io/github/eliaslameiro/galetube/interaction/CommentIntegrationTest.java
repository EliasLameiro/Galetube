package io.github.eliaslameiro.galetube.interaction;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.interaction.dto.comment.CommentRequest;
import io.github.eliaslameiro.galetube.interaction.dto.comment.CommentResponse;
import io.github.eliaslameiro.galetube.interaction.exception.comment.CommentAccessDeniedException;
import io.github.eliaslameiro.galetube.interaction.exception.comment.CommentNotFoundException;
import io.github.eliaslameiro.galetube.interaction.service.comment.CommentService;
import io.github.eliaslameiro.galetube.shared.security.JwtService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.user.domain.User;
import io.github.eliaslameiro.galetube.user.domain.UserRepository;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.exception.video.VideoNotFoundException;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CommentIntegrationTest {

    private static final PageRequest RECIENTES = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));

    @Autowired
    private CommentService commentService;

    @Autowired
    private VideoService videoService;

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

    private Requester dueno;
    private Requester ana;
    private Requester luis;
    private UUID videoId;

    @BeforeEach
    void unVideoYTresUsuarios() {
        dueno = new Requester(usuario("dueno"), Role.USER);
        ana = new Requester(usuario("ana"), Role.USER);
        luis = new Requester(usuario("luis"), Role.USER);
        videoId = video(Visibility.PUBLIC);
    }

    @AfterEach
    void limpiar() {
        videos.forEach(id -> {
            jdbcTemplate.update("DELETE FROM comments WHERE video_id = UUID_TO_BIN(?)", id.toString());
            videoRepository.findById(id).ifPresent(videoRepository::delete);
        });
        usuarios.forEach(userRepository::deleteById);
    }

    @Test
    void comentarDevuelveElComentarioConSuAutorYSinEditar() {
        CommentResponse comentario = commentService.create(videoId, new CommentRequest("¡Qué buen vídeo!"), ana);

        assertThat(comentario.id()).isNotNull();
        assertThat(comentario.body()).isEqualTo("¡Qué buen vídeo!");
        assertThat(comentario.author().id()).isEqualTo(ana.id());
        assertThat(comentario.author().username()).startsWith("ana");
        assertThat(comentario.createdAt()).isNotNull();
        assertThat(comentario.updatedAt()).isNull();
    }

    @Test
    void losComentariosSeListanDelMasNuevoAlMasViejoYPaginados() {
        UUID primero = comentar(ana, "Primero");
        UUID segundo = comentar(luis, "Segundo");
        UUID tercero = comentar(ana, "Tercero");

        Page<CommentResponse> todos = commentService.list(videoId, null, RECIENTES);
        Page<CommentResponse> primeraPagina = commentService.list(videoId, null,
                PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "id")));

        assertThat(todos.getContent()).extracting(CommentResponse::id).containsExactly(tercero, segundo, primero);
        assertThat(primeraPagina.getContent()).hasSize(2);
        assertThat(primeraPagina.getTotalElements()).isEqualTo(3);
    }

    @Test
    void noSePuedeComentarNiLeerComentariosDeUnVideoPrivadoAjeno() {
        UUID privado = video(Visibility.PRIVATE);

        assertThatThrownBy(() -> commentService.create(privado, new CommentRequest("Hola"), ana))
                .isInstanceOf(VideoNotFoundException.class);
        assertThatThrownBy(() -> commentService.list(privado, ana, RECIENTES))
                .isInstanceOf(VideoNotFoundException.class);
    }

    @Test
    void elAutorPuedeEditarYQuedaMarcadoComoEditado() {
        UUID comentario = comentar(ana, "Con una faltá");

        CommentResponse editado = commentService.edit(comentario, new CommentRequest("Sin faltas"), ana);

        assertThat(editado.body()).isEqualTo("Sin faltas");
        assertThat(editado.updatedAt()).isNotNull().isAfterOrEqualTo(editado.createdAt());
        CommentResponse guardado = commentService.list(videoId, null, RECIENTES).getContent().getFirst();
        assertThat(guardado.body()).isEqualTo("Sin faltas");
        assertThat(guardado.updatedAt()).isEqualTo(editado.updatedAt());
    }

    @Test
    void niElDuenoDelVideoNiUnAdminPuedenEditarUnComentarioAjeno() {
        UUID comentario = comentar(ana, "Mis palabras");

        assertThatThrownBy(() -> commentService.edit(comentario, new CommentRequest("Otras"), dueno))
                .isInstanceOf(CommentAccessDeniedException.class);
        assertThatThrownBy(() -> commentService.edit(comentario, new CommentRequest("Otras"),
                new Requester(UUID.randomUUID(), Role.ADMIN)))
                .isInstanceOf(CommentAccessDeniedException.class);
        assertThat(commentService.list(videoId, null, RECIENTES).getContent().getFirst().body()).isEqualTo("Mis palabras");
    }

    @Test
    void elAutorPuedeBorrarSuComentario() {
        UUID comentario = comentar(ana, "Me arrepiento");

        commentService.delete(comentario, ana);

        assertThat(commentService.list(videoId, null, RECIENTES)).isEmpty();
    }

    @Test
    void elDuenoDelVideoPuedeBorrarCualquierComentario() {
        UUID comentario = comentar(ana, "Spam");

        commentService.delete(comentario, dueno);

        assertThat(commentService.list(videoId, null, RECIENTES)).isEmpty();
    }

    @Test
    void otroUsuarioNoPuedeBorrarloPeroUnAdminSi() {
        UUID comentario = comentar(ana, "Opinión");

        assertThatThrownBy(() -> commentService.delete(comentario, luis))
                .isInstanceOf(CommentAccessDeniedException.class);

        commentService.delete(comentario, new Requester(UUID.randomUUID(), Role.ADMIN));
        assertThat(commentService.list(videoId, null, RECIENTES)).isEmpty();
    }

    @Test
    void editarOBorrarUnComentarioQueNoExisteFalla() {
        assertThatThrownBy(() -> commentService.edit(UUID.randomUUID(), new CommentRequest("Hola"), ana))
                .isInstanceOf(CommentNotFoundException.class);
        assertThatThrownBy(() -> commentService.delete(UUID.randomUUID(), ana))
                .isInstanceOf(CommentNotFoundException.class);
    }

    @Test
    void alBorrarElVideoSeBorranSusComentarios() {
        comentar(ana, "Uno");
        comentar(luis, "Dos");

        videoService.delete(videoId, dueno);

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM comments WHERE video_id = UUID_TO_BIN(?)",
                Integer.class, videoId.toString())).isZero();
    }

    @Test
    void laApiExigeTokenParaComentarYValidaElTexto() throws Exception {
        String json = "{\"body\":\"Desde la API\"}";

        mockMvc.perform(post("/api/videos/{id}/comments", videoId)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/videos/{id}/comments", videoId)
                        .header(HttpHeaders.AUTHORIZATION, token(ana))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/videos/{id}/comments", videoId)
                        .header(HttpHeaders.AUTHORIZATION, token(ana))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body").value("Desde la API"))
                .andExpect(jsonPath("$.author.id").value(ana.id().toString()))
                .andExpect(jsonPath("$.updatedAt").doesNotExist());

        mockMvc.perform(get("/api/videos/{id}/comments", videoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void laApiDeEditarYBorrarDevuelve403SiNoPuedes() throws Exception {
        UUID comentario = comentar(ana, "Opinión");
        String json = "{\"body\":\"Opinión corregida\"}";

        mockMvc.perform(patch("/api/comments/{id}", comentario).header(HttpHeaders.AUTHORIZATION, token(luis))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/comments/{id}", comentario).header(HttpHeaders.AUTHORIZATION, token(ana))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("Opinión corregida"))
                .andExpect(jsonPath("$.updatedAt").exists());

        mockMvc.perform(delete("/api/comments/{id}", comentario).header(HttpHeaders.AUTHORIZATION, token(luis)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/comments/{id}", comentario).header(HttpHeaders.AUTHORIZATION, token(ana)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/comments/{id}", comentario).header(HttpHeaders.AUTHORIZATION, token(ana)))
                .andExpect(status().isNotFound());
    }

    private UUID comentar(Requester autor, String texto) {
        return commentService.create(videoId, new CommentRequest(texto), autor).id();
    }

    private String token(Requester quien) {
        return "Bearer " + jwtService.generateToken(quien.id().toString(), Map.of("role", "USER"));
    }

    private UUID usuario(String prefijo) {
        String nombre = prefijo + UUID.randomUUID().toString().substring(0, 8);
        UUID id = userRepository.save(new User(nombre, nombre + "@ejemplo.com", "hash")).getId();
        usuarios.add(id);
        return id;
    }

    private UUID video(Visibility visibility) {
        Video video = videoRepository.save(new Video(dueno.id(), "Con comentarios", null, visibility));
        video.prepareUpload();
        video.markAsProcessing("video/mp4", 10L);
        video.markAsReady(Duration.ofSeconds(2), Video.keyFor(video.getId(), "720p.mp4"), Video.keyFor(video.getId(), "thumbnail.jpg"));
        UUID id = videoRepository.save(video).getId();
        videos.add(id);
        return id;
    }
}
