package io.github.eliaslameiro.galetube.user.dto.avatar;

import jakarta.validation.constraints.NotBlank;

public record ConfirmAvatarRequest(@NotBlank String key) {
}
