package io.github.eliaslameiro.galetube.video.messaging;

import java.util.UUID;

public record VideoUploadedEvent(UUID videoId) {
}
