package io.github.eliaslameiro.galetube.user.dto.auth;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void admiteUnaContrasenaDe72Bytes() {
        assertThat(validator.validate(conContrasena("a".repeat(72)))).isEmpty();
        assertThat(validator.validate(conContrasena("ñ".repeat(36)))).isEmpty();
    }

    @Test
    void rechazaUnaContrasenaDeMasDe72BytesAunqueTengaMenosDe72Letras() {
        assertThat(validator.validate(conContrasena("ñ".repeat(37))))
                .singleElement()
                .satisfies(error -> assertThat(error.getPropertyPath()).hasToString("password"));
    }

    private RegisterRequest conContrasena(String password) {
        return new RegisterRequest("ana", "ana@example.com", password);
    }
}
