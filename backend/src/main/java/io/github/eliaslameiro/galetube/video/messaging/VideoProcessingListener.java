package io.github.eliaslameiro.galetube.video.messaging;

import io.github.eliaslameiro.galetube.video.service.processing.VideoProcessingService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VideoProcessingListener {

    private final VideoProcessingService processingService;

    @RabbitListener(queues = VideoMessagingConfig.PROCESSING_QUEUE) //Crea un hilo que escucha la cola
    public void onVideoUploaded(VideoUploadedEvent event) {
        processingService.process(event.videoId());
    }
}