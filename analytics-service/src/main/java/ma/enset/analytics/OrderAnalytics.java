package ma.enset.analytics;


import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.*;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.processor.ProcessorContext;
import org.apache.kafka.streams.state.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Configuration
@EnableKafkaStreams
@RestController
public class OrderAnalytics {
    private static final String SEEN = "processed-order-ids";
    private static final String WINDOWS = "orders-by-five-seconds";
    private final ObjectProvider<StreamsBuilderFactoryBean> factory;

    public OrderAnalytics(ObjectProvider<StreamsBuilderFactoryBean> factory) {
        this.factory = factory;
    }

    @Bean
    KTable<Windowed<String>, String> orderWindows(StreamsBuilder builder) {
        var strings = Serdes.String();
        builder.addStateStore(Stores.keyValueStoreBuilder(
                Stores.persistentKeyValueStore(SEEN), strings, strings));
        return builder.stream("orders-created", Consumed.with(strings, strings))
                .transformValues(UniqueOrders::new, SEEN)
                .filter((id, amount) -> amount != null)
                .selectKey((id, amount) -> "orders")
                .groupByKey(Grouped.with(strings, strings))
                .windowedBy(TimeWindows.ofSizeAndGrace(Duration.ofSeconds(5), Duration.ofMinutes(1)))
                .aggregate(() -> "0|0", (key, amount, previous) -> {
                    String[] pair = previous.split("[|]");
                    return (Long.parseLong(pair[0]) + 1) + "|" +
                            new BigDecimal(pair[1]).add(new BigDecimal(amount)).toPlainString();
                }, Materialized.<String, String, WindowStore<Bytes, byte[]>>as(WINDOWS)
                        .withKeySerde(strings).withValueSerde(strings).withRetention(Duration.ofHours(1)));
    }

    @GetMapping("/analytics/orders")
    public List<WindowSummary> windows() {
        var streams = factory.getObject().getKafkaStreams();
        if (streams == null || streams.state() != KafkaStreams.State.RUNNING) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Projection Kafka indisponible");
        }
        List<WindowSummary> result = new ArrayList<>();
        try {
            var store = streams.store(StoreQueryParameters.fromNameAndType(
                    WINDOWS, QueryableStoreTypes.<String, String>windowStore()));
            try (var entries = store.fetch("orders", Instant.now().minus(Duration.ofHours(1)), Instant.now())) {
                entries.forEachRemaining(entry -> {
                    var start = Instant.ofEpochMilli(entry.key);
                    String[] pair = entry.value.split("[|]");
                    result.add(new WindowSummary(start, start.plusSeconds(5), Long.parseLong(pair[0]), new BigDecimal(pair[1])));
                });
            }
        } catch (InvalidStateStoreException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Projection Kafka en restauration");
        }
        return result.stream().sorted(Comparator.comparing(WindowSummary::start).reversed()).limit(60).toList();
    }

    public record WindowSummary(Instant start, Instant end, long count, BigDecimal total) {}

    static class UniqueOrders implements ValueTransformerWithKey<String, String, String> {
        private KeyValueStore<String, String> seen;

        @Override
        public void init(ProcessorContext context) {
            seen = context.getStateStore(SEEN);
        }

        @Override
        public String transform(String id, String amount) {
            if (id == null || amount == null || seen.get(id) != null) {
                return null;
            }
            seen.put(id, "seen");
            return amount;
        }

        @Override
        public void close() {}
    }
}
