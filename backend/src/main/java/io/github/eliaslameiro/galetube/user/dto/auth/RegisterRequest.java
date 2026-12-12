package io.github.eliaslameiro.galetube.user.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.github.eliaslameiro.galetube.shared.validation.MaxBytes;

public record RegisterRequest(

        @NotBlank
        @Size(min=3, max=30)
        @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "solo puede contener letras, números y guiones bajos")
        String username,

        @NotBlank
        @Email
        @Size(max = 254)
        String email,

        @NotBlank
        @Size(min= 8)
        @MaxBytes(72)
        String password
        ) {
}
