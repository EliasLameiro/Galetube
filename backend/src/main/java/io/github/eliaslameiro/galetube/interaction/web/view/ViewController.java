package io.github.eliaslameiro.galetube.interaction.web.view;

import io.github.eliaslameiro.galetube.interaction.dto.view.ViewCountResponse;
import io.github.eliaslameiro.galetube.interaction.service.view.ViewService;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/videos/{videoId}/views")
@RequiredArgsConstructor
public class ViewController {

    private final ViewService viewService;

    @PostMapping
    public ViewCountResponse registerView(@PathVariable UUID videoId, @AuthenticationPrincipal Requester requester,
                                            HttpServletRequest request) {
        return viewService.registerView(videoId, requester, request.getRemoteAddr());
    }

    @GetMapping
    public ViewCountResponse count(@PathVariable UUID videoId, @AuthenticationPrincipal Requester requester) {
        return viewService.count(videoId, requester);
    }
}