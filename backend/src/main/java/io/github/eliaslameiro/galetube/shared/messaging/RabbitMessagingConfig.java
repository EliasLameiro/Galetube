package io.github.eliaslameiro.galetube.shared.messaging;

import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration 
public class RabbitMessagingConfig {
   

    //Necesario para evitar que utilice el SimpleMessageConverter y falle al deserializar el mensaje
    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}

