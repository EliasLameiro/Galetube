package io.github.eliaslameiro.galetube.interaction;

import io.github.eliaslameiro.galetube.interaction.config.view.ViewProperties;
import io.github.eliaslameiro.galetube.interaction.service.view.ViewerFingerprint;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.shared.security.Role;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ViewerFingerprintTest {

    private final ViewerFingerprint huella = conSecreto("un-secreto-de-pruebas-suficientemente-largo");

    @Test
    void laMismaPersonaDaSiempreLaMismaHuella() {
        Requester ana = new Requester(UUID.randomUUID(), Role.USER);

        assertThat(huella.of(ana, "10.0.0.1")).isEqualTo(huella.of(ana, "10.0.0.2"));
        assertThat(huella.of(null, "10.0.0.1")).isEqualTo(huella.of(null, "10.0.0.1"));
    }

    @Test
    void personasDistintasDanHuellasDistintas() {
        assertThat(huella.of(null, "10.0.0.1")).isNotEqualTo(huella.of(null, "10.0.0.2"));
        assertThat(huella.of(new Requester(UUID.randomUUID(), Role.USER), "10.0.0.1"))
                .isNotEqualTo(huella.of(new Requester(UUID.randomUUID(), Role.USER), "10.0.0.1"));
    }

    @Test
    void sinElSecretoNoSePuedeCalcularLaHuella() throws Exception {
        String sinSecreto = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest("ip:10.0.0.1".getBytes(StandardCharsets.UTF_8)));
        ViewerFingerprint otroSecreto = conSecreto("otro-secreto-distinto-tambien-bastante-largo");

        assertThat(huella.of(null, "10.0.0.1"))
                .hasSize(64)
                .isNotEqualTo(sinSecreto)
                .isNotEqualTo(otroSecreto.of(null, "10.0.0.1"));
    }

    private static ViewerFingerprint conSecreto(String secreto) {
        return new ViewerFingerprint(new ViewProperties(secreto));
    }
}
