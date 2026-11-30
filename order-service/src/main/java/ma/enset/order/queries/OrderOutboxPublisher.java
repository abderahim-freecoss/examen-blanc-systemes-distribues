package ma.enset.order.queries;


import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "orders.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class OrderOutboxPublisher {
    private final OrderOutboxRepository repository;
    private final KafkaTemplate<String, String> kafka;

    public OrderOutboxPublisher(OrderOutboxRepository repository, KafkaTemplate<String, String> kafka) {
        this.repository = repository;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelay = 1000)
    public void publish() throws Exception {
        for (OrderOutbox event : repository.findTop50BySentFalseOrderByOrderedAtAsc()) {
            kafka.send(new ProducerRecord<>("orders-created", null, event.orderedAt().toEpochMilli(),
                    event.id(), event.total().toPlainString())).get(5, TimeUnit.SECONDS);
            event.markSent();
            repository.save(event);
        }
    }
}
