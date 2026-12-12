package io.github.eliaslameiro.galetube.user.dto.avatar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AvatarUploadRequest(
        @NotBlank String contentType,
        @NotNull @Positive Long sizeBytes
) {

}
