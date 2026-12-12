package io.github.eliaslameiro.galetube.interaction.service.subscription;

import io.github.eliaslameiro.galetube.interaction.domain.subscription.ChannelSubscriberCount;
import io.github.eliaslameiro.galetube.interaction.domain.subscription.ChannelSubscriberCountRepository;
import io.github.eliaslameiro.galetube.interaction.domain.subscription.SubscriptionId;
import io.github.eliaslameiro.galetube.interaction.domain.subscription.SubscriptionRepository;
import io.github.eliaslameiro.galetube.interaction.dto.subscription.SubscriptionStatusResponse;
import io.github.eliaslameiro.galetube.interaction.exception.subscription.SelfSubscriptionException;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.user.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final UserService userService;
    private final SubscriptionRepository subscriptionRepository;
    private final ChannelSubscriberCountRepository subscriberCountRepository;

    @Transactional
    public SubscriptionStatusResponse subscribe(UUID channelId, Requester requester) {
        if (requester.is(channelId)) {
            throw new SelfSubscriptionException();
        }
        userService.ensureExists(channelId);

        if (subscriptionRepository.insertIfAbsent(requester.id(), channelId) == 1) {
            subscriberCountRepository.increment(channelId);
        }

        return new SubscriptionStatusResponse(contar(channelId), true);
    }

    @Transactional
    public SubscriptionStatusResponse unsubscribe(UUID channelId, Requester requester) {
        userService.ensureExists(channelId);

        if (subscriptionRepository.deleteIfPresent(requester.id(), channelId) == 1) {
            subscriberCountRepository.decrement(channelId);
        }

        return new SubscriptionStatusResponse(contar(channelId), false);
    }

    @Transactional(readOnly = true)
    public SubscriptionStatusResponse status(UUID channelId, Requester requester) {
        userService.ensureExists(channelId);

        boolean subscribedByMe = requester != null
                && subscriptionRepository.existsById(new SubscriptionId(requester.id(), channelId));

        return new SubscriptionStatusResponse(contar(channelId), subscribedByMe);
    }

    private long contar(UUID channelId) {
        return subscriberCountRepository.findById(channelId)
                .map(ChannelSubscriberCount::getSubscriberCount)
                .orElse(0L);
    }
}