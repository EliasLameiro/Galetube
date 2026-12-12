package io.github.eliaslameiro.galetube.interaction;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import io.github.eliaslameiro.galetube.interaction.dto.subscription.SubscriptionStatusResponse;
import io.github.eliaslameiro.galetube.interaction.exception.subscription.SelfSubscriptionException;
import io.github.eliaslameiro.galetube.interaction.service.subscription.SubscriptionService;
import io.github.eliaslameiro.galetube.shared.security.JwtService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import io.github.eliaslameiro.galetube.user.domain.User;
import io.github.eliaslameiro.galetube.user.domain.UserRepository;
import io.github.eliaslameiro.galetube.user.exception.user.UserNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
class SubscriptionIntegrationTest {

    @Autowired
    private SubscriptionService subscriptionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private MockMvc mockMvc;

    private final List<UUID> usuarios = new ArrayList<>();

    private UUID canal;
    private Requester ana;
    private Requester luis;

    @BeforeEach
    void unCanalYDosUsuarios() {
        canal = usuario();
        ana = new Requester(usuario(), Role.USER);
        luis = new Requester(usuario(), Role.USER);
    }

    @AfterEach
    void limpiar() {
        usuarios.forEach(id -> {
            jdbcTemplate.update("DELETE FROM subscriptions WHERE channel_id = UUID_TO_BIN(?) OR subscriber_id = UUID_TO_BIN(?)",
                    id.toString(), id.toString());
            jdbcTemplate.update("DELETE FROM channel_subscriber_counts WHERE channel_id = UUID_TO_BIN(?)", id.toString());
            userRepository.deleteById(id);
        });
    }

    @Test
    void suscribirseDosVecesSoloCuentaUna() {
        subscriptionService.subscribe(canal, ana);

        assertThat(subscriptionService.subscribe(canal, ana)).isEqualTo(new SubscriptionStatusResponse(1, true));
    }

    @Test
    void cadaUsuarioSumaSuSuscripcion() {
        subscriptionService.subscribe(canal, ana);

        assertThat(subscriptionService.subscribe(canal, luis).subscriberCount()).isEqualTo(2);
    }

    @Test
    void desuscribirseRestaYRepetirloNoBajaDeCero() {
        subscriptionService.subscribe(canal, ana);

        assertThat(subscriptionService.unsubscribe(canal, ana)).isEqualTo(new SubscriptionStatusResponse(0, false));
        assertThat(subscriptionService.unsubscribe(canal, ana)).isEqualTo(new SubscriptionStatusResponse(0, false));
    }

    @Test
    void elEstadoIndicaSiEstoySuscrito() {
        subscriptionService.subscribe(canal, ana);

        assertThat(subscriptionService.status(canal, ana)).isEqualTo(new SubscriptionStatusResponse(1, true));
        assertThat(subscriptionService.status(canal, luis)).isEqualTo(new SubscriptionStatusResponse(1, false));
        assertThat(subscriptionService.status(canal, null)).isEqualTo(new SubscriptionStatusResponse(1, false));
    }

    @Test
    void noPuedesSuscribirteATuPropioCanal() {
        Requester duenoDelCanal = new Requester(canal, Role.USER);

        assertThatThrownBy(() -> subscriptionService.subscribe(canal, duenoDelCanal))
                .isInstanceOf(SelfSubscriptionException.class);
    }

    @Test
    void noPuedesSuscribirteAUnCanalQueNoExiste() {
        assertThatThrownBy(() -> subscriptionService.subscribe(UUID.randomUUID(), ana))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void muchasSuscripcionesALaVezCuentanTodas() throws Exception {
        List<Requester> seguidores = IntStream.range(0, 20)
                .mapToObj(i -> new Requester(usuario(), Role.USER))
                .toList();
        List<Callable<SubscriptionStatusResponse>> tareas = seguidores.stream()
                .<Callable<SubscriptionStatusResponse>>map(seguidor -> () -> subscriptionService.subscribe(canal, seguidor))
                .toList();

        try (ExecutorService hilos = Executors.newFixedThreadPool(tareas.size())) {
            for (var resultado : hilos.invokeAll(tareas)) {
                resultado.get();
            }
        }

        assertThat(subscriptionService.status(canal, null).subscriberCount()).isEqualTo(20);
    }

    @Test
    void verLasSuscripcionesEsPublicoYSuscribirseATiMismoDa400() throws Exception {
        mockMvc.perform(get("/api/channels/{id}/subscription", canal))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subscriberCount").value(0))
                .andExpect(jsonPath("$.subscribedByMe").value(false));

        mockMvc.perform(put("/api/channels/{id}/subscription", canal))
                .andExpect(status().isUnauthorized());

        String tokenDelDueno = jwtService.generateToken(canal.toString(), Map.of("role", "USER"));
        mockMvc.perform(put("/api/channels/{id}/subscription", canal)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDelDueno))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/channels/{id}/subscription", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    private UUID usuario() {
        String nombre = "u" + UUID.randomUUID().toString().substring(0, 8);
        UUID id = userRepository.save(new User(nombre, nombre + "@ejemplo.com", "hash")).getId();
        usuarios.add(id);
        return id;
    }
}
