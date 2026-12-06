package io.github.eliaslameiro.galetube.video.messaging;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest 
@Import (TestcontainersConfiguration.class)
public class VideoMessagingConfigTest {

    @Autowired 
    private AmqpAdmin amqpAdmin;

    @Test 
    void declaraLaColaDeProcesadoYSuDeadLetterQueue() {
        assertThat(amqpAdmin.getQueueInfo(VideoMessagingConfig.PROCESSING_QUEUE)).isNotNull();
        assertThat(amqpAdmin.getQueueInfo(VideoMessagingConfig.PROCESSING_DLQ)).isNotNull();
    }

}
