package io.github.eliaslameiro.galetube.interaction.listener;

import io.github.eliaslameiro.galetube.interaction.domain.VideoLikeCountRepository;
import io.github.eliaslameiro.galetube.interaction.domain.VideoLikeRepository;
import io.github.eliaslameiro.galetube.video.event.VideoDeletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VideoDeletedListener {

    private final VideoLikeRepository likeRepository;
    private final VideoLikeCountRepository likeCountRepository;

    @EventListener
    public void onVideoDeleted(VideoDeletedEvent event) {
        likeRepository.deleteAllByVideoId(event.videoId());
        likeCountRepository.deleteByVideoId(event.videoId());
    }
}