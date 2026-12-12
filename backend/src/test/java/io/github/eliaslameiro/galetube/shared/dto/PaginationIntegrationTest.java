package io.github.eliaslameiro.galetube.shared.dto;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PaginationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void ordenarPorUnCampoQueNoExisteDevuelve400() throws Exception {
        mockMvc.perform(get("/api/videos").param("sort", "noexiste"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("No se puede ordenar por 'noexiste'"));
    }

    @Test
    void elTamanoDePaginaTieneUnMaximo() throws Exception {
        mockMvc.perform(get("/api/videos").param("size", "2000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));
    }
}
