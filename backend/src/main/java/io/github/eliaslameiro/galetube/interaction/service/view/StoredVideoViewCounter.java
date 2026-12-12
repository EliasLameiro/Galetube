package io.github.eliaslameiro.galetube.interaction.service.view;

import io.github.eliaslameiro.galetube.interaction.domain.view.VideoViewCount;
import io.github.eliaslameiro.galetube.interaction.domain.view.VideoViewCountRepository;
import io.github.eliaslameiro.galetube.video.service.video.VideoViewCounter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class StoredVideoViewCounter implements VideoViewCounter{

    private final VideoViewCountRepository viewCountRepository;

    @Override
    public Map<UUID, Long> countByVideoIds(Collection<UUID> videoIds) {
        return viewCountRepository.findAllById(videoIds).stream()
                .collect(Collectors.toMap(VideoViewCount::getVideoId, VideoViewCount::getViewCount));
    }
}
