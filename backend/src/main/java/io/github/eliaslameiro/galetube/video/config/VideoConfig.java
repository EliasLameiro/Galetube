package io.github.eliaslameiro.galetube.video.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration 
@EnableConfigurationProperties({VideoProperties.class, ProcessingProperties.class, SweepProperties.class}) 
public class VideoConfig {
}
