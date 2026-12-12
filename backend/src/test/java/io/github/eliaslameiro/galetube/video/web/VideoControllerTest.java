package io.github.eliaslameiro.galetube.video.web;

import io.github.eliaslameiro.galetube.shared.security.JwtService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.shared.security.SecurityConfig;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.dto.video.AuthorResponse;
import io.github.eliaslameiro.galetube.video.dto.video.CreateVideoResponse;
import io.github.eliaslameiro.galetube.video.dto.video.UpdateVideoRequest;
import io.github.eliaslameiro.galetube.video.dto.upload.UploadResponse;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import io.github.eliaslameiro.galetube.video.exception.upload.InvalidUploadException;
import io.github.eliaslameiro.galetube.video.exception.video.VideoAccessDeniedException;
import io.github.eliaslameiro.galetube.video.exception.upload.VideoFileNotUploadedException;
import io.github.eliaslameiro.galetube.video.exception.video.VideoNotFoundException;
import io.github.eliaslameiro.galetube.video.exception.upload.VideoNotUploadingException;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VideoController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "galetube.jwt.secret=Z2FsZXR1YmUtdGVzdC1zZWNyZXQtMzItYnl0ZXMhISE=",
        "galetube.jwt.expiration=1h"
})
class VideoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private VideoService videoService;

    private final UUID userId = UUID.randomUUID();
    private final UUID videoId = UUID.randomUUID();

    private Requester requester() {
        return new Requester(userId, Role.USER);
    }

    private String token() {
        return jwtService.generateToken(userId.toString(), Map.of("role", "USER"));
    }

    private VideoResponse respuesta(String titulo) {
        return new VideoResponse(videoId, new AuthorResponse(userId, "elias"), titulo,
                "Descripcion", Visibility.PUBLIC, VideoStatus.READY, 125_400L, 7L,
                URI.create("http://s3/miniatura"), URI.create("http://s3/video"), Instant.now(), Instant.now());
    }

    private MockHttpServletRequestBuilder patchAutenticado(String body) {
        return patch("/api/videos/" + videoId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }


    @Test
    void elDuenoEditaYRecibe200() throws Exception {
        given(videoService.update(eq(videoId), eq(requester()), any())).willReturn(respuesta("Titulo editado"));

        mockMvc.perform(patchAutenticado("{\"title\":\"Titulo editado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(videoId.toString()))
                .andExpect(jsonPath("$.title").value("Titulo editado"));
    }

    @Test
    void elIdDelTokenEsElQueLlegaAlServicioYNoElDelCuerpo() throws Exception {
        given(videoService.update(any(), any(), any())).willReturn(respuesta("Titulo editado"));

        mockMvc.perform(patchAutenticado("{\"ownerId\":\"" + UUID.randomUUID() + "\",\"title\":\"Titulo editado\"}"))
                .andExpect(status().isOk());

        verify(videoService).update(eq(videoId), eq(requester()), any());
    }

    @Test
    void losCamposDesconocidosDelCuerpoSeIgnoran() throws Exception {
        given(videoService.update(any(), any(), any())).willReturn(respuesta("Titulo editado"));

        mockMvc.perform(patchAutenticado("{\"id\":\"" + UUID.randomUUID()
                        + "\",\"createdAt\":\"2000-01-01T00:00:00Z\",\"title\":\"Titulo editado\"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<UpdateVideoRequest> captor = ArgumentCaptor.forClass(UpdateVideoRequest.class);
        verify(videoService).update(any(), any(), captor.capture());
        assertThat(captor.getValue().title()).isEqualTo("Titulo editado");
        assertThat(captor.getValue().description()).isNull();
        assertThat(captor.getValue().visibility()).isNull();
    }

    @Test
    void elCuerpoVacioEsUnPatchValido() throws Exception {
        given(videoService.update(any(), any(), any())).willReturn(respuesta("Titulo original"));

        mockMvc.perform(patchAutenticado("{}"))
                .andExpect(status().isOk());
    }


    @Test
    void sinTokenDevuelve401YNoLlegaAlServicio() throws Exception {
        mockMvc.perform(patch("/api/videos/" + videoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"hackeado\"}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(videoService);
    }

    @Test
    void siElServicioNiegaElAccesoDevuelve403() throws Exception {
        willThrow(new VideoAccessDeniedException("No puedes editar un video que no es tuyo"))
                .given(videoService).update(any(), any(), any());

        mockMvc.perform(patchAutenticado("{\"title\":\"hackeado\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("No puedes editar un video que no es tuyo"));
    }

    @Test
    void siElServicioNoEncuentraElVideoDevuelve404() throws Exception {
        willThrow(new VideoNotFoundException("No existe el video"))
                .given(videoService).update(any(), any(), any());

        mockMvc.perform(patchAutenticado("{\"title\":\"x\"}"))
                .andExpect(status().isNotFound());
    }


    @Test
    void elTituloEnBlancoDevuelve400ConElCampoSenalado() throws Exception {
        mockMvc.perform(patchAutenticado("{\"title\":\"     \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(videoService);
    }

    @Test
    void elTituloDemasiadoLargoDevuelve400() throws Exception {
        String largo = "a".repeat(101);

        mockMvc.perform(patchAutenticado("{\"title\":\"" + largo + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(videoService);
    }

    @Test
    void unaVisibilidadInventadaDevuelve400() throws Exception {
        mockMvc.perform(patchAutenticado("{\"visibility\":\"SECRETO\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(videoService);
    }


    @Test
    void elDetalleDeUnVideoEsPublico() throws Exception {
        given(videoService.getById(videoId, null)).willReturn(respuesta("Titulo"));

        mockMvc.perform(get("/api/videos/" + videoId))
                .andExpect(status().isOk());
    }

    @Test
    void misVideosExigeToken() throws Exception {
        mockMvc.perform(get("/api/videos/mine"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(videoService);
    }

    @Test
    void elDuenoBorraYRecibe204() throws Exception {
        mockMvc.perform(delete("/api/videos/" + videoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token()))
                .andExpect(status().isNoContent());

        verify(videoService).delete(videoId, requester());
    }

    @Test
    void borrarSinTokenDevuelve401YNoLlegaAlServicio() throws Exception {
        mockMvc.perform(delete("/api/videos/" + videoId))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(videoService);
    }

    @Test
    void siElServicioNiegaElBorradoDevuelve403() throws Exception {
        willThrow(new VideoAccessDeniedException("No puedes borrar un video que no es tuyo"))
                .given(videoService).delete(any(), any());

        mockMvc.perform(delete("/api/videos/" + videoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("No puedes borrar un video que no es tuyo"));
    }

    @Test
    void borrarUnVideoQueNoExisteDevuelve404() throws Exception {
        willThrow(new VideoNotFoundException("No existe el video"))
                .given(videoService).delete(any(), any());

        mockMvc.perform(delete("/api/videos/" + videoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token()))
                .andExpect(status().isNotFound());
    }

    private static final String CREAR_VIDEO = """
            {"title":"Mi viaje","visibility":"PUBLIC","contentType":"video/mp4","sizeBytes":1000}""";

    private final UploadResponse urlFirmada = new UploadResponse(
            URI.create("http://almacenamiento/firmada"), Map.of("content-type", "video/mp4"), Instant.now());

    private MockHttpServletRequestBuilder postAutenticado(String url, String body) {
        return post(url)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    @Test
    void crearDevuelve201ConLocationElVideoYLaUrlDeSubida() throws Exception {
        given(videoService.create(eq(requester()), any()))
                .willReturn(new CreateVideoResponse(respuesta("Mi viaje"), urlFirmada));

        mockMvc.perform(postAutenticado("/api/videos", CREAR_VIDEO))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost/api/videos/" + videoId))
                .andExpect(jsonPath("$.video.id").value(videoId.toString()))
                .andExpect(jsonPath("$.upload.url").value("http://almacenamiento/firmada"))
                .andExpect(jsonPath("$.upload.headers.content-type").value("video/mp4"));
    }

    @Test
    void crearSinContentTypeNiTamanoDevuelve400ConLosCamposSenalados() throws Exception {
        mockMvc.perform(postAutenticado("/api/videos", "{\"title\":\"Mi viaje\",\"visibility\":\"PUBLIC\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.contentType").exists())
                .andExpect(jsonPath("$.errors.sizeBytes").exists());

        verifyNoInteractions(videoService);
    }

    @Test
    void crearConUnTamanoNegativoDevuelve400() throws Exception {
        mockMvc.perform(postAutenticado("/api/videos",
                        "{\"title\":\"Mi viaje\",\"visibility\":\"PUBLIC\",\"contentType\":\"video/mp4\",\"sizeBytes\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sizeBytes").exists());

        verifyNoInteractions(videoService);
    }

    @Test
    void siElServicioRechazaElFicheroDevuelve400ConElMotivo() throws Exception {
        willThrow(new InvalidUploadException("Tipo de fichero no permitido: application/x-msdownload"))
                .given(videoService).create(any(), any());

        mockMvc.perform(postAutenticado("/api/videos", CREAR_VIDEO))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Tipo de fichero no permitido: application/x-msdownload"));
    }

    @Test
    void crearSinTokenDevuelve401YNoLlegaAlServicio() throws Exception {
        mockMvc.perform(post("/api/videos").contentType(MediaType.APPLICATION_JSON).content(CREAR_VIDEO))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(videoService);
    }

    @Test
    void renovarLaUrlDevuelve200ConLaNuevaUrl() throws Exception {
        given(videoService.renewUploadUrl(eq(videoId), eq(requester()), any())).willReturn(urlFirmada);

        mockMvc.perform(postAutenticado("/api/videos/" + videoId + "/upload-url",
                        "{\"contentType\":\"video/mp4\",\"sizeBytes\":1000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("http://almacenamiento/firmada"));
    }

    @Test
    void renovarLaUrlDeUnVideoYaListoDevuelve409() throws Exception {
        willThrow(new VideoNotUploadingException(videoId))
                .given(videoService).renewUploadUrl(any(), any(), any());

        mockMvc.perform(postAutenticado("/api/videos/" + videoId + "/upload-url",
                        "{\"contentType\":\"video/mp4\",\"sizeBytes\":1000}"))
                .andExpect(status().isConflict());
    }

    @Test
    void renovarLaUrlSinTokenDevuelve401() throws Exception {
        mockMvc.perform(post("/api/videos/" + videoId + "/upload-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contentType\":\"video/mp4\",\"sizeBytes\":1000}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(videoService);
    }

    @Test
    void confirmarLaSubidaDevuelve200ConElVideo() throws Exception {
        given(videoService.completeUpload(videoId, requester())).willReturn(respuesta("Mi viaje"));

        mockMvc.perform(post("/api/videos/" + videoId + "/upload-complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"));
    }

    @Test
    void confirmarSinFicheroSubidoDevuelve409ConElMotivo() throws Exception {
        willThrow(new VideoFileNotUploadedException(videoId))
                .given(videoService).completeUpload(any(), any());

        mockMvc.perform(post("/api/videos/" + videoId + "/upload-complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Todavía no se ha subido el fichero del vídeo " + videoId));
    }

    @Test
    void confirmarLaSubidaSinTokenDevuelve401() throws Exception {
        mockMvc.perform(post("/api/videos/" + videoId + "/upload-complete"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(videoService);
    }
}
