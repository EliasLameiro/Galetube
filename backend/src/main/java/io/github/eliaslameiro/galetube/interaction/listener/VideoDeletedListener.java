package io.github.eliaslameiro.galetube.interaction.listener;

import io.github.eliaslameiro.galetube.interaction.domain.comment.CommentRepository;
import io.github.eliaslameiro.galetube.interaction.domain.view.DailyViewRepository;
import io.github.eliaslameiro.galetube.interaction.domain.like.VideoLikeCountRepository;
import io.github.eliaslameiro.galetube.interaction.domain.like.VideoLikeRepository;
import io.github.eliaslameiro.galetube.interaction.domain.view.VideoViewCountRepository;
import io.github.eliaslameiro.galetube.video.event.VideoDeletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VideoDeletedListener {

    private final VideoLikeRepository likeRepository;
    private final VideoLikeCountRepository likeCountRepository;
    private final VideoViewCountRepository viewCountRepository;
    private final DailyViewRepository dailyViewRepository;
    private final CommentRepository commentRepository;

    @EventListener
    public void onVideoDeleted(VideoDeletedEvent event) {
        likeRepository.deleteAllByVideoId(event.videoId());
        likeCountRepository.deleteByVideoId(event.videoId());
        viewCountRepository.deleteByVideoId(event.videoId());
        dailyViewRepository.deleteAllByVideoId(event.videoId());
        commentRepository.deleteAllByVideoId(event.videoId());
    }
}