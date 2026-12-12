package io.github.eliaslameiro.galetube.interaction.domain.like;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

@Embeddable // No es una tabla por sí misma, sino que se utiliza como clave primaria compuesta en otra entidad
public record VideoLikeId(
        @Column(name = "video_id") UUID videoId,
        @Column(name = "user_id") UUID userId
) implements Serializable {
}