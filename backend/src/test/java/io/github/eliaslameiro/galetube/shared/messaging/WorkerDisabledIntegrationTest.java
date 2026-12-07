package io.github.eliaslameiro.galetube.shared.messaging;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.rabbitmq.listener.simple.auto-startup=false")
@Import(TestcontainersConfiguration.class)
class WorkerDisabledIntegrationTest {

    @Autowired
    private RabbitListenerEndpointRegistry listeners;

    @Test
    void sinElRolDeWorkerLosListenersExistenPeroNoConsumen() {
        assertThat(listeners.getListenerContainers())
                .isNotEmpty()
                .noneMatch(container -> container.isRunning());
    }
}
