package io.github.eliaslameiro.galetube.interaction.service.comment;

import io.github.eliaslameiro.galetube.interaction.domain.comment.Comment;
import io.github.eliaslameiro.galetube.interaction.domain.comment.CommentRepository;
import io.github.eliaslameiro.galetube.interaction.dto.comment.CommentRequest;
import io.github.eliaslameiro.galetube.interaction.dto.comment.CommentResponse;
import io.github.eliaslameiro.galetube.interaction.exception.comment.CommentAccessDeniedException;
import io.github.eliaslameiro.galetube.interaction.exception.comment.CommentNotFoundException;
import io.github.eliaslameiro.galetube.shared.security.Permission;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.user.service.user.UserService;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collector;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class CommentService {

    private static final Logger auditoria = LoggerFactory.getLogger("AUDITORIA");
    private static final String AUTOR_DESCONOCIDO = "usuario eliminado";

    private final CommentRepository commentRepository;
    private final VideoService videoService;
    private final UserService userService;
    private final Clock clock;

    @Transactional
    public CommentResponse create(UUID videoId, CommentRequest request, Requester requester) {
        videoService.ensureVisible(videoId, requester);

        Comment comment = commentRepository.saveAndFlush(new Comment(videoId, requester.id(), request.body()));

        return conAutor(comment);
    }

    @Transactional(readOnly = true)
    public Page<CommentResponse> list(UUID videoId, Requester requester, Pageable pageable) {
        videoService.ensureVisible(videoId, requester);

        Page<Comment> page = commentRepository.findByVideoId(videoId, pageable);

        Set<UUID> authorIds = page.stream().map(Comment::getAuthorId).collect(Collectors.toSet());
        
        Map<UUID, String> usernames = userService.getUsernamesByIds(authorIds);

        return page.map(comment -> CommentResponse.from(comment, usernames.getOrDefault(comment.getAuthorId(), AUTOR_DESCONOCIDO)));
    }

    @Transactional
    public CommentResponse edit(UUID commentId, CommentRequest request, Requester requester) {
        Comment comment = findOrThrow(commentId);

        if (!requester.is(comment.getAuthorId())) {
            throw new CommentAccessDeniedException("Solo el autor puede editar su comentario");
        }

        comment.edit(request.body(), clock.instant().truncatedTo(ChronoUnit.MICROS));

        return conAutor(comment);
    }

    @Transactional
    public void delete(UUID commentId, Requester requester) {
        Comment comment = findOrThrow(commentId);

        if (!puedeBorrar(comment, requester)) {
            throw new CommentAccessDeniedException("Solo el autor del comentario o el dueño del vídeo pueden borrarlo");
        }

        commentRepository.delete(comment);
    }

    private Comment findOrThrow(UUID commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundException("No existe el comentario con id " + commentId));
    }

    private CommentResponse conAutor(Comment comment) {
        return CommentResponse.from(comment,
                userService.findUsernameById(comment.getAuthorId()).orElse(AUTOR_DESCONOCIDO));
    }

    private boolean puedeBorrar(Comment comment, Requester requester) {
        if (requester.is(comment.getAuthorId())) {
            return true;
        }
        if (requester.is(videoService.getOwnerId(comment.getVideoId()))) {
            return true;
        }
        if (requester.can(Permission.DELETE_ANY_COMMENT)) {
            auditoria.warn("accion=borrar-comentario permiso={} usuario={} rol={} comentario={} autor={}",
                    Permission.DELETE_ANY_COMMENT, requester.id(), requester.role(), comment.getId(), comment.getAuthorId());
            return true;
        }
        return false;
    }
}
