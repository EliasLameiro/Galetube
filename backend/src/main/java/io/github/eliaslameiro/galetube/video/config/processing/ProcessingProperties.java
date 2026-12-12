package io.github.eliaslameiro.galetube.video.config.processing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "galetube.processing")
public record ProcessingProperties(
        @NotBlank String ffmpegPath,
        @NotBlank String ffprobePath,
        @NotNull Duration probeTimeout,
        @NotNull Duration transcodeTimeout
) {

}
