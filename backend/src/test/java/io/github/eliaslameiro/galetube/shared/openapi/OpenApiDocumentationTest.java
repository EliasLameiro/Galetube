package io.github.eliaslameiro.galetube.shared.openapi;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void laDescripcionDeLaApiEsPublicaYDeclaraElJwt() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Galetube API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearer.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].bearer").exists())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists())
                .andExpect(jsonPath("$.paths['/api/videos/{id}/upload-complete'].post").exists())
                .andExpect(jsonPath("$.paths['/api/videos'].get.parameters[*].name")
                        .value(hasItems("page", "size", "sort")));
    }

    @Test
    void documentaLosCodigosDeRespuestaDeCadaEndpoint() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.responses.keys()")
                        .value(containsInAnyOrder("201", "400", "409")))
                .andExpect(jsonPath("$.paths['/api/videos/{id}'].patch.responses.keys()")
                        .value(containsInAnyOrder("200", "400", "401", "403", "404")))
                .andExpect(jsonPath("$.paths['/api/videos/{id}'].delete.responses.keys()")
                        .value(containsInAnyOrder("204", "401", "403", "404")))
                .andExpect(jsonPath("$.paths['/api/users/{id}/avatar'].get.responses.keys()")
                        .value(containsInAnyOrder("302", "404")))
                .andExpect(jsonPath("$.paths['/api/comments/{commentId}'].delete.responses.keys()")
                        .value(containsInAnyOrder("204", "401", "403", "404")));
    }

    @Test
    void losErroresUsanProblemDetailSalvoEl401() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/videos/{id}'].get.responses['404'].content['application/problem+json'].schema['$ref']")
                        .value("#/components/schemas/ProblemDetail"))
                .andExpect(jsonPath("$.paths['/api/users/me'].get.responses['401'].content").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.ProblemDetail.properties.detail").exists());
    }

    @Test
    void swaggerUiEsAccesibleSinToken() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void elRestoDeLaApiSigueProtegida() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }
}
