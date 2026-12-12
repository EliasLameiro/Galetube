package io.github.eliaslameiro.galetube.shared.openapi;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.util.Map;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Galetube API",
                version = "v1",
                description = "API de una plataforma de vídeos con usuarios, subida directa a S3, procesado con FFmpeg y reproducción por streaming"),
        security = @SecurityRequirement(name = "bearer"))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

    private static final String PROBLEM_JSON = "application/problem+json";
    private static final String PROBLEM_DETAIL_REF = "#/components/schemas/ProblemDetail";

    private static final Map<HttpStatus, String> DESCRIPCIONES = Map.of(
            HttpStatus.BAD_REQUEST, "Datos de entrada no válidos",
            HttpStatus.UNAUTHORIZED, "Falta el token o no es válido",
            HttpStatus.FORBIDDEN, "No tienes permiso para esta acción",
            HttpStatus.NOT_FOUND, "No existe o no es visible para ti",
            HttpStatus.CONFLICT, "Choca con el estado actual del recurso");

    @Bean
    OperationCustomizer respuestasDeError() {
        return (operation, handlerMethod) -> {
            ErrorResponses errores = handlerMethod.getMethodAnnotation(ErrorResponses.class);
            if (errores != null) {
                for (HttpStatus status : errores.value()) {
                    operation.getResponses().addApiResponse(String.valueOf(status.value()), conProblemDetail(status));
                }
            }
            return operation;
        };
    }

    @Bean
    OpenApiCustomizer esquemaProblemDetail() {
        return openApi -> ModelConverters.getInstance().readAll(ProblemDetail.class)
                .forEach(openApi.getComponents()::addSchemas);
    }

    private static ApiResponse conProblemDetail(HttpStatus status) {
        ApiResponse respuesta = new ApiResponse()
                .description(DESCRIPCIONES.getOrDefault(status, status.getReasonPhrase()));
        if (status == HttpStatus.UNAUTHORIZED) {
            return respuesta;
        }
        return respuesta.content(new Content().addMediaType(PROBLEM_JSON,
                        new MediaType().schema(new Schema<>().$ref(PROBLEM_DETAIL_REF))));
    }
}
