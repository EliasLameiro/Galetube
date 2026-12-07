package io.github.eliaslameiro.galetube.shared.messaging;

import io.github.eliaslameiro.galetube.video.messaging.VideoUploadedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RabbitMessagingConfigTest {

    @Test
    void losMensajesViajanComoJson() {
        UUID videoId = UUID.randomUUID();

        Message mensaje = new RabbitMessagingConfig().messageConverter()
                .toMessage(new VideoUploadedEvent(videoId), new MessageProperties());

        assertThat(mensaje.getMessageProperties().getContentType()).isEqualTo("application/json");
        assertThat(new String(mensaje.getBody(), StandardCharsets.UTF_8))
                .isEqualTo("{\"videoId\":\"" + videoId + "\"}");
    }
}
