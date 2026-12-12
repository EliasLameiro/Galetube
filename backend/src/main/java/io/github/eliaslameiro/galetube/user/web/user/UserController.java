package io.github.eliaslameiro.galetube.user.web.user;

import io.github.eliaslameiro.galetube.shared.openapi.ErrorResponses;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.user.dto.user.UserResponse;
import io.github.eliaslameiro.galetube.user.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @ErrorResponses({HttpStatus.UNAUTHORIZED})
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Requester requester) {
        return userService.getById(requester.id());
    }
}