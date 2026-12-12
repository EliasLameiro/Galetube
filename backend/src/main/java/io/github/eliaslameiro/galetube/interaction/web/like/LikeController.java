package io.github.eliaslameiro.galetube.interaction.web.like;

import io.github.eliaslameiro.galetube.interaction.dto.like.LikeStatusResponse;
import io.github.eliaslameiro.galetube.interaction.service.like.LikeService;
import io.github.eliaslameiro.galetube.shared.openapi.ErrorResponses;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/videos/{videoId}")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;

    @ErrorResponses({HttpStatus.UNAUTHORIZED, HttpStatus.NOT_FOUND})
    @PutMapping("/like")
    public LikeStatusResponse like(@PathVariable UUID videoId, @AuthenticationPrincipal Requester requester) {
        return likeService.like(videoId, requester);
    }
    
    @ErrorResponses({HttpStatus.UNAUTHORIZED, HttpStatus.NOT_FOUND})
    @DeleteMapping("/like")
    public LikeStatusResponse unlike(@PathVariable UUID videoId, @AuthenticationPrincipal Requester requester) {
        return likeService.unlike(videoId, requester);
    }

    @ErrorResponses({HttpStatus.NOT_FOUND})
    @GetMapping("/likes")
    public LikeStatusResponse status(@PathVariable UUID videoId, @AuthenticationPrincipal Requester requester) {
        return likeService.status(videoId, requester);
    }
}
