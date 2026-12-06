package io.github.eliaslameiro.galetube.video.processing;

import java.time.Duration;

public record VideoMetadata(Duration duration, int width, int height) {
}