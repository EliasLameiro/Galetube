package io.github.eliaslameiro.galetube.video.dto.video;

import io.github.eliaslameiro.galetube.video.dto.upload.UploadResponse;

public record CreateVideoResponse(VideoResponse video, UploadResponse upload) {
}
