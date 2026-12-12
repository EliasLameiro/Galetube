package io.github.eliaslameiro.galetube.interaction.domain.like;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "video_like_counts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VideoLikeCount {

    @Id
    private UUID videoId;

    @Column(nullable = false)
    private long likeCount;
}