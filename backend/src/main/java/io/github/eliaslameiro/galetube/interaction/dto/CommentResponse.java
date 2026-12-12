package io.github.eliaslameiro.galetube.interaction.dto;

import io.github.eliaslameiro.galetube.video.dto.AuthorResponse;
import io.github.eliaslameiro.galetube.interaction.domain.Comment;
import io.github.eliaslameiro.galetube.video.dto.AuthorResponse;

import java.time.Instant;
import java.util.UUID;


public record CommentResponse(UUID id, AuthorResponse author, String body, Instant createdAt, Instant updatedAt) {

    public static CommentResponse from(Comment comment, String authorName) {
        return new CommentResponse(
                comment.getId(),
                new AuthorResponse(comment.getAuthorId(), authorName),
                comment.getBody(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }

}
