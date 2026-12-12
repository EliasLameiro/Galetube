package io.github.eliaslameiro.galetube.interaction.service.like;

import io.github.eliaslameiro.galetube.interaction.domain.like.VideoLikeCount;
import io.github.eliaslameiro.galetube.interaction.domain.like.VideoLikeCountRepository;
import io.github.eliaslameiro.galetube.interaction.domain.like.VideoLikeId;
import io.github.eliaslameiro.galetube.interaction.domain.like.VideoLikeRepository;
import io.github.eliaslameiro.galetube.interaction.dto.like.LikeStatusResponse;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service 
@RequiredArgsConstructor 
public class LikeService {

    private final VideoLikeRepository likeRepository;
    private final VideoLikeCountRepository likeCountRepository;
    private final VideoService videoService;

    @Transactional
    public LikeStatusResponse like(UUID videoId, Requester requester) {
        videoService.ensureVisible(videoId, requester);

        if(likeRepository.insertIfAbsent(videoId, requester.id()) > 0) {
            likeCountRepository.increment(videoId);
        }

        return new LikeStatusResponse(countLikes(videoId), true);
    }

    @Transactional
    public LikeStatusResponse unlike(UUID videoId, Requester requester) {
        videoService.ensureVisible(videoId, requester);

        if(likeRepository.deleteIfPresent(videoId, requester.id()) > 0) {
            likeCountRepository.decrement(videoId);
        }
        
        return new LikeStatusResponse(countLikes(videoId), false);
    }

    @Transactional(readOnly = true)
    public LikeStatusResponse status(UUID videoId, Requester requester) {
        videoService.ensureVisible(videoId, requester);

        boolean likedByMe = requester != null && likeRepository.existsById(new VideoLikeId(videoId, requester.id()));
        long likeCount = countLikes(videoId);

        return new LikeStatusResponse(likeCount, likedByMe);
    }

    private long countLikes(UUID videoId) {
        Optional<VideoLikeCount> contador = likeCountRepository.findById(videoId);
        if (contador.isPresent()) {
            return contador.get().getLikeCount();
        }
        return 0L;
    }
}
