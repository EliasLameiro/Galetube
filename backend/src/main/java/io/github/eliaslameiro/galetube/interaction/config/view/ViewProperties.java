package io.github.eliaslameiro.galetube.interaction.config.view;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "galetube.views")
public record ViewProperties(
        @NotBlank
        @Size(min = 32)
        String hashSecret
) {
}