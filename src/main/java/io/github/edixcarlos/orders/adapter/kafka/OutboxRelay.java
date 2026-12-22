package io.github.edixcarlos.orders.adapter.kafka;

import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Moves committed events from the outbox to Kafka. If the process dies between the send and the
 * commit, the event is sent again: delivery is at least once and the consumer removes duplicates.
 */
@Component
class OutboxRelay {
    private static final int BATCH_SIZE = 100;

    record Message(long position, String topic, String messageKey, String payload) {}

    private final JdbcClient jdbc;
    private final KafkaTemplate<String, String> kafka;

    OutboxRelay(JdbcClient jdbc, KafkaTemplate<String, String> kafka) {
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    /** SKIP LOCKED lets several instances share the work without sending the same row twice. */
    @Scheduled(fixedDelayString = "${outbox.poll-interval}")
    @Transactional(rollbackFor = Exception.class)
    public void relay() throws Exception {
        List<Message> batch = jdbc.sql("""
                        SELECT position, topic, message_key, payload FROM outbox
                        WHERE published_at IS NULL ORDER BY position LIMIT ? FOR UPDATE SKIP LOCKED""")
                .param(BATCH_SIZE)
                .query(Message.class)
                .list();
        for (Message message : batch) {
            kafka.send(message.topic(), message.messageKey(), message.payload()).get(10, TimeUnit.SECONDS);
            jdbc.sql("UPDATE outbox SET published_at = now() WHERE position = ?").param(message.position()).update();
        }
    }
}
