package io.github.eliaslameiro.galetube.interaction.dto.comment;

import io.github.eliaslameiro.galetube.video.dto.video.AuthorResponse;
import io.github.eliaslameiro.galetube.interaction.domain.comment.Comment;
import io.github.eliaslameiro.galetube.video.dto.video.AuthorResponse;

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
