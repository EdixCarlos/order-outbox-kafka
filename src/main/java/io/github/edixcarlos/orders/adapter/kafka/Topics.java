package io.github.edixcarlos.orders.adapter.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

@Configuration
class Topics {
    static final String ORDER_PLACED = "orders.placed";
    static final String ORDER_PLACED_DLT = ORDER_PLACED + "-dlt";

    @Bean
    NewTopic orderPlaced() {
        return TopicBuilder.name(ORDER_PLACED).partitions(3).build();
    }

    @Bean
    NewTopic orderPlacedDeadLetters() {
        return TopicBuilder.name(ORDER_PLACED_DLT).partitions(3).build();
    }

    /** Three retries, then the dead letter topic, so one bad message never blocks its partition. */
    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<String, String> kafka) {
        var handler = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafka), new FixedBackOff(500, 3));
        handler.addNotRetryableExceptions(JacksonException.class);
        return handler;
    }
}
