package io.github.eliaslameiro.galetube.user.web.auth;

import io.github.eliaslameiro.galetube.shared.openapi.ErrorResponses;
import io.github.eliaslameiro.galetube.user.dto.auth.AuthResponse;
import io.github.eliaslameiro.galetube.user.dto.auth.LoginRequest;
import io.github.eliaslameiro.galetube.user.dto.auth.RegisterRequest;
import io.github.eliaslameiro.galetube.user.exception.auth.InvalidCredentialsException;
import io.github.eliaslameiro.galetube.user.exception.auth.UserAlreadyExistsException;
import io.github.eliaslameiro.galetube.user.service.auth.AuthService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @ApiResponse(responseCode = "201", description = "Usuario registrado")
    @ErrorResponses({HttpStatus.BAD_REQUEST, HttpStatus.CONFLICT})
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        AuthResponse authResponse = authService.register(registerRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse);
    }

    @ErrorResponses({HttpStatus.BAD_REQUEST, HttpStatus.UNAUTHORIZED})
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        return ResponseEntity.status(HttpStatus.OK).body(authService.login(loginRequest));
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ProblemDetail handleUserAlreadyExistsException(UserAlreadyExistsException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentialsException(InvalidCredentialsException e){
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }
}
