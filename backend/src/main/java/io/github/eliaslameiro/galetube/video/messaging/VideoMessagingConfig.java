package io.github.eliaslameiro.galetube.video.messaging;

import org.springframework.context.annotation.Bean;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Configuration;

@Configuration 
public class VideoMessagingConfig {

    public static final String EXCHANGE = "galetube.videos";
    public static final String PROCESSING_QUEUE = "galetube.video.processing";
    public static final String UPLOADED_ROUTING_KEY = "video.uploaded";

    public static final String DEAD_LETTER_EXCHANGE = "galetube.videos.dlx";
    public static final String PROCESSING_DLQ = "galetube.video.processing.dlq";

    //Cola y Exchange para el procesamiento de videos
    @Bean
    TopicExchange videoExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE).durable(true).build();
    }

    @Bean
    Queue processingQueue() {
        return QueueBuilder.durable(PROCESSING_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(PROCESSING_DLQ)
                .build();
    }

    @Bean
    Binding processingBinding(TopicExchange videoExchange, Queue processingQueue) {
        return BindingBuilder.bind(processingQueue).to(videoExchange).with(UPLOADED_ROUTING_KEY);
    }

    //Cola y Exchange para los mensajes que no se han podido procesar
    @Bean
    DirectExchange deadLetterExchange() {
        return ExchangeBuilder.directExchange(DEAD_LETTER_EXCHANGE).durable(true).build();
    }

    @Bean
    Queue processingDeadLetterQueue() {
        return QueueBuilder.durable(PROCESSING_DLQ).build();
    }

    @Bean
    Binding processingDeadLetterBinding(DirectExchange deadLetterExchange, Queue processingDeadLetterQueue) {
        return BindingBuilder.bind(processingDeadLetterQueue).to(deadLetterExchange).with(PROCESSING_DLQ);
    }
}