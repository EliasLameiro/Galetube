
package io.github.eliaslameiro.galetube.interaction.service.view;

import io.github.eliaslameiro.galetube.interaction.config.view.ViewProperties;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

@Component
public class ViewerFingerprint {

    private static final String ALGORITMO = "HmacSHA256";

    private final SecretKeySpec clave;

    public ViewerFingerprint(ViewProperties properties) {
        this.clave = new SecretKeySpec(properties.hashSecret().getBytes(StandardCharsets.UTF_8), ALGORITMO);
    }

    public String of(Requester requester, String ip) {
        String quien = requester != null ? "user:" + requester.id() : "ip:" + ip;
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(clave);
            return HexFormat.of().formatHex(mac.doFinal(quien.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}