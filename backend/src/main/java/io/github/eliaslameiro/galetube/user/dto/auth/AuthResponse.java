package io.github.eliaslameiro.galetube.user.dto.auth;

import io.github.eliaslameiro.galetube.user.dto.user.UserResponse;

public record AuthResponse(String token, UserResponse user) {
}
