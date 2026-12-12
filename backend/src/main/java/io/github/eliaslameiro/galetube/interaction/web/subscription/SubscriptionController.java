package io.github.eliaslameiro.galetube.interaction.web.subscription;

import io.github.eliaslameiro.galetube.interaction.dto.subscription.SubscriptionStatusResponse;
import io.github.eliaslameiro.galetube.interaction.exception.subscription.SelfSubscriptionException;
import io.github.eliaslameiro.galetube.interaction.service.subscription.SubscriptionService;
import io.github.eliaslameiro.galetube.shared.openapi.ErrorResponses;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/channels/{channelId}/subscription")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @ErrorResponses({HttpStatus.BAD_REQUEST, HttpStatus.UNAUTHORIZED, HttpStatus.NOT_FOUND})
    @PutMapping
    public SubscriptionStatusResponse subscribe(@PathVariable UUID channelId,
                                                @AuthenticationPrincipal Requester requester) {
        return subscriptionService.subscribe(channelId, requester);
    }

    @ErrorResponses({HttpStatus.UNAUTHORIZED, HttpStatus.NOT_FOUND})
    @DeleteMapping
    public SubscriptionStatusResponse unsubscribe(@PathVariable UUID channelId,
                                                  @AuthenticationPrincipal Requester requester) {
        return subscriptionService.unsubscribe(channelId, requester);
    }

    @ErrorResponses({HttpStatus.NOT_FOUND})
    @GetMapping
    public SubscriptionStatusResponse status(@PathVariable UUID channelId,
                                             @AuthenticationPrincipal Requester requester) {
        return subscriptionService.status(channelId, requester);
    }

    @ExceptionHandler(SelfSubscriptionException.class)
    public ProblemDetail handleSelfSubscription(SelfSubscriptionException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
