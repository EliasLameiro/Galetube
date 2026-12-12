package io.github.eliaslameiro.galetube.video.service.channel;

import io.github.eliaslameiro.galetube.user.service.user.UserService;
import io.github.eliaslameiro.galetube.video.dto.video.AuthorResponse;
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
public class ChannelService {

    private final UserService userService;
    private final VideoService videoService;

    @Transactional(readOnly = true)
    public AuthorResponse get(UUID channelId) {
        return new AuthorResponse(channelId, userService.getById(channelId).username());
    }

    @Transactional(readOnly = true)
    public Page<VideoResponse> listVideos(UUID channelId, Pageable pageable) {
        userService.ensureExists(channelId);
        return videoService.listPublicByOwners(List.of(channelId), pageable);
    }
}
