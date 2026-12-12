package io.github.eliaslameiro.galetube.interaction.domain.like;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "video_likes", indexes = @Index(name = "idx_video_likes_user", columnList = "user_id, created_at"))
@Getter 
@NoArgsConstructor(access = AccessLevel.PROTECTED) 
public class VideoLike {

    @EmbeddedId // Clave primaria compuesta
    private VideoLikeId id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

}
