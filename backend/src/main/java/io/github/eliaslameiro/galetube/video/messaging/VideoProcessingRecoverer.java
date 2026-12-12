package io.github.eliaslameiro.galetube.video.messaging;

import io.github.eliaslameiro.galetube.video.service.processing.VideoProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class VideoProcessingRecoverer extends RejectAndDontRequeueRecoverer {

    private final JsonMapper jsonMapper;
    private final VideoProcessingService processingService;

    @Override
    public void recover(Message message, Throwable cause) {
        if (VideoMessagingConfig.PROCESSING_QUEUE.equals(message.getMessageProperties().getConsumerQueue())) {
            marcarFallido(message);
        }
        super.recover(message, cause);
    }

    private void marcarFallido(Message message) {
        try {
            VideoUploadedEvent event = jsonMapper.readValue(message.getBody(), VideoUploadedEvent.class); //Convertimos el mensaje (bytes) a un evento
            processingService.markAsFailed(event.videoId());
        } catch (RuntimeException e) {
            log.error("No se pudo marcar como fallido el vídeo del mensaje; queda en PROCESSING", e);
        }
    }
}
