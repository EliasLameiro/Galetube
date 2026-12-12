package io.github.eliaslameiro.galetube.video.web.channel;

import io.github.eliaslameiro.galetube.shared.dto.PageResponse;
import io.github.eliaslameiro.galetube.shared.openapi.ErrorResponses;
import io.github.eliaslameiro.galetube.video.dto.video.AuthorResponse;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import io.github.eliaslameiro.galetube.video.service.channel.ChannelService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/channels/{channelId}")
@RequiredArgsConstructor
public class ChannelController {

    private final ChannelService channelService;

    @ErrorResponses({HttpStatus.NOT_FOUND})
    @GetMapping
    public AuthorResponse get(@PathVariable UUID channelId) {
        return channelService.get(channelId);
    }

    @ErrorResponses({HttpStatus.NOT_FOUND})
    @GetMapping("/videos")
    public PageResponse<VideoResponse> listVideos(
            @PathVariable UUID channelId,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.from(channelService.listVideos(channelId, pageable));
    }
}
