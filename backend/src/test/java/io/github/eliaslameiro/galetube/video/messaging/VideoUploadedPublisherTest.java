package io.github.eliaslameiro.galetube.video.messaging;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VideoUploadedPublisherTest {

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AmqpAdmin amqpAdmin;

    private final UUID videoId = UUID.randomUUID();

    @BeforeEach
    void colaVacia() {
        amqpAdmin.purgeQueue(VideoMessagingConfig.PROCESSING_QUEUE, false);
    }

    @Test
    void trasElCommitElMensajeLlegaALaColaDeProcesado() {
        transactionTemplate.executeWithoutResult(status ->
                events.publishEvent(new VideoUploadedEvent(videoId)));

        VideoUploadedEvent recibido = rabbitTemplate.receiveAndConvert(
                VideoMessagingConfig.PROCESSING_QUEUE, 5_000, new ParameterizedTypeReference<>() { });

        assertThat(recibido).isEqualTo(new VideoUploadedEvent(videoId));
    }

    @Test
    void elMensajeViajaComoJson() {
        transactionTemplate.executeWithoutResult(status ->
                events.publishEvent(new VideoUploadedEvent(videoId)));

        Message mensaje = rabbitTemplate.receive(VideoMessagingConfig.PROCESSING_QUEUE, 5_000);

        assertThat(mensaje).isNotNull();
        assertThat(mensaje.getMessageProperties().getContentType()).isEqualTo("application/json");
        assertThat(new String(mensaje.getBody(), StandardCharsets.UTF_8))
                .isEqualTo("{\"videoId\":\"" + videoId + "\"}");
    }

    @Test
    void siLaTransaccionHaceRollbackNoSePublicaNada() {
        transactionTemplate.executeWithoutResult(status -> {
            events.publishEvent(new VideoUploadedEvent(videoId));
            status.setRollbackOnly();
        });

        VideoUploadedEvent recibido = rabbitTemplate.receiveAndConvert(
                VideoMessagingConfig.PROCESSING_QUEUE, 1_000, new ParameterizedTypeReference<>() { });

        assertThat(recibido).isNull();
    }
}
