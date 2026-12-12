package io.github.eliaslameiro.galetube.video.exception.video;

public class VideoAccessDeniedException extends RuntimeException {
    public VideoAccessDeniedException(String message) {
        super(message);
    }
}
