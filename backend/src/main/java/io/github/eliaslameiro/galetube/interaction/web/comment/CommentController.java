package io.github.eliaslameiro.galetube.interaction.web.comment;

import io.github.eliaslameiro.galetube.interaction.dto.comment.CommentRequest;
import io.github.eliaslameiro.galetube.interaction.dto.comment.CommentResponse;
import io.github.eliaslameiro.galetube.interaction.exception.comment.CommentAccessDeniedException;
import io.github.eliaslameiro.galetube.interaction.service.comment.CommentService;
import io.github.eliaslameiro.galetube.shared.dto.PageResponse;
import io.github.eliaslameiro.galetube.shared.openapi.ErrorResponses;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @ErrorResponses({HttpStatus.BAD_REQUEST, HttpStatus.UNAUTHORIZED, HttpStatus.NOT_FOUND})
    @PostMapping("/api/videos/{videoId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse create(@PathVariable UUID videoId, 
                                  @Valid @RequestBody CommentRequest request,
                                  @AuthenticationPrincipal Requester requester) {

        return commentService.create(videoId, request, requester);
    }
    
    @ErrorResponses({HttpStatus.NOT_FOUND})
    @GetMapping("/api/videos/{videoId}/comments")
    public PageResponse<CommentResponse> list(@PathVariable UUID videoId,
                                              @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable,
                                              @AuthenticationPrincipal Requester requester) {

        return PageResponse.from(commentService.list(videoId, requester, pageable));
    }

    @ErrorResponses({HttpStatus.BAD_REQUEST, HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN, HttpStatus.NOT_FOUND})
    @PatchMapping("/api/comments/{commentId}")
    public CommentResponse edit(@PathVariable UUID commentId,
                                @Valid @RequestBody CommentRequest request,
                                @AuthenticationPrincipal Requester requester) {
        return commentService.edit(commentId, request, requester);
    }

    @ErrorResponses({HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN, HttpStatus.NOT_FOUND})
    @DeleteMapping("/api/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID commentId, @AuthenticationPrincipal Requester requester) {
        commentService.delete(commentId, requester);
    }

    @ExceptionHandler(CommentAccessDeniedException.class)
    public ProblemDetail handleCommentAccessDenied(CommentAccessDeniedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
    }
}
