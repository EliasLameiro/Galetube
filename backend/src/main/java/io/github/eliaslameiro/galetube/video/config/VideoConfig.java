package io.github.eliaslameiro.galetube.video.config;

import io.github.eliaslameiro.galetube.video.config.maintenance.SweepProperties;
import io.github.eliaslameiro.galetube.video.config.processing.ProcessingProperties;
import io.github.eliaslameiro.galetube.video.config.video.VideoProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration 
@EnableConfigurationProperties({VideoProperties.class, ProcessingProperties.class, SweepProperties.class}) 
public class VideoConfig {
}
