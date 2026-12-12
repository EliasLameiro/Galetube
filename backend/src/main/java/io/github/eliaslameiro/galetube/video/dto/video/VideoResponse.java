package io.github.eliaslameiro.galetube.video.dto.video;

import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.domain.Visibility;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

public record VideoResponse(

        UUID id,
        AuthorResponse author,
        String title,
        String description,
        Visibility visibility,
        VideoStatus status,
        Long durationMs,
        Long viewCount,
        URI thumbnailUrl,
        URI playbackUrl,
        Instant createdAt,
        Instant updatedAt

) {

    public static VideoResponse from(Video video, String authorUsername, Long viewCount, URI thumbnailUrl, URI playbackUrl) {
        return new VideoResponse(
                video.getId(),
                new AuthorResponse(video.getOwnerId(), authorUsername),
                video.getTitle(),
                video.getDescription(),
                video.getVisibility(),
                video.getStatus(),
                video.getDurationMs(),
                viewCount,
                thumbnailUrl,
                playbackUrl,
                video.getCreatedAt(),
                video.getUpdatedAt()
        );
    }
}