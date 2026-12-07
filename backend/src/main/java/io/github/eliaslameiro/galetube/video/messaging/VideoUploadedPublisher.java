package io.github.eliaslameiro.galetube.video.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class VideoUploadedPublisher {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVideoUploaded(VideoUploadedEvent event) {
        publish(event.videoId());
    }

    public void publish(UUID videoId) {
        try {
            rabbitTemplate.convertAndSend(
                    VideoMessagingConfig.EXCHANGE, VideoMessagingConfig.UPLOADED_ROUTING_KEY,
                    new VideoUploadedEvent(videoId));
        } catch (AmqpException e) {
            log.warn("No se pudo publicar el vídeo {} para procesarlo; queda en PROCESSING hasta el barrido",
                    videoId, e);
        }
    }
}
