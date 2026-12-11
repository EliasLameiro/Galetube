package io.github.eliaslameiro.galetube.interaction.service;

import io.github.eliaslameiro.galetube.interaction.domain.DailyViewRepository;
import io.github.eliaslameiro.galetube.interaction.domain.VideoViewCount;
import io.github.eliaslameiro.galetube.interaction.domain.VideoViewCountRepository;
import io.github.eliaslameiro.galetube.interaction.dto.ViewCountResponse;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.video.service.VideoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ViewService {

    private final VideoService videoService;
    private final DailyViewRepository dailyViewRepository;
    private final VideoViewCountRepository viewCountRepository;
    private final ViewerFingerprint viewerFingerprint;

    @Transactional
    public ViewCountResponse registerView(UUID videoId, Requester requester, String ip) {
        videoService.ensureVisible(videoId, requester);

        if (dailyViewRepository.insertIfAbsent(videoId, viewerFingerprint.of(requester, ip)) == 1) {
            viewCountRepository.increment(videoId);
        }

        return new ViewCountResponse(contar(videoId));
    }

    @Transactional(readOnly = true)
    public ViewCountResponse count(UUID videoId, Requester requester) {
        videoService.ensureVisible(videoId, requester);

        return new ViewCountResponse(contar(videoId));
    }

    private long contar(UUID videoId) {
        return viewCountRepository.findById(videoId)
                .map(VideoViewCount::getViewCount)
                .orElse(0L);
    }
}
