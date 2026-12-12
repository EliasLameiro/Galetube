package io.github.eliaslameiro.galetube.interaction.config;

import io.github.eliaslameiro.galetube.interaction.config.view.ViewProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ViewProperties.class)
public class InteractionConfig {
}