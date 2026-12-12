package io.github.eliaslameiro.galetube.interaction.service.feed;

import io.github.eliaslameiro.galetube.interaction.domain.subscription.SubscriptionRepository;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FeedService {

    private final SubscriptionRepository subscriptionRepository;
    private final VideoService videoService;

    @Transactional(readOnly = true)
    public Page<VideoResponse> feed(Requester requester, Pageable pageable) {
        List<UUID> canales = subscriptionRepository.findChannelIdsBySubscriberId(requester.id());

        return videoService.listPublicByOwners(canales, pageable);
    }
}