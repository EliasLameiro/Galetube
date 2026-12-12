package io.github.eliaslameiro.galetube.interaction.web.like;

import io.github.eliaslameiro.galetube.interaction.dto.like.LikeStatusResponse;
import io.github.eliaslameiro.galetube.interaction.service.like.LikeService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/api/videos/{videoId}")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;

    @PutMapping("/like")
    public LikeStatusResponse like(@PathVariable UUID videoId, @AuthenticationPrincipal Requester requester) {
        return likeService.like(videoId, requester);
    }
    
    @DeleteMapping("/like")
    public LikeStatusResponse unlike(@PathVariable UUID videoId, @AuthenticationPrincipal Requester requester) {
        return likeService.unlike(videoId, requester);
    }

    @GetMapping("/likes")
    public LikeStatusResponse status(@PathVariable UUID videoId, @AuthenticationPrincipal Requester requester) {
        return likeService.status(videoId, requester);
    }
}
