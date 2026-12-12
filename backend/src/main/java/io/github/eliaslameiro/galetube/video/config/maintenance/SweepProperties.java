package io.github.eliaslameiro.galetube.video.config.maintenance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "galetube.video.sweep")
public record SweepProperties(
        @NotBlank String cron,
        @NotNull Duration stuckProcessingAfter,
        @NotNull Duration abandonedUploadAfter
) {
}
