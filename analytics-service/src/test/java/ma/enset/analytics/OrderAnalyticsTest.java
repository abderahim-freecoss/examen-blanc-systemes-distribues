package ma.enset.analytics;

import java.time.Instant;
import java.util.Properties;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderAnalyticsTest {
    @Test
    void groupsUniqueOrdersIntoFiveSecondWindows() {
        var builder = new StreamsBuilder();
        new OrderAnalytics(null).orderWindows(builder);
        var properties = new Properties();
        properties.put(StreamsConfig.APPLICATION_ID_CONFIG, "orders-test");
        properties.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");

        try (var driver = new TopologyTestDriver(builder.build(), properties)) {
            var input = driver.createInputTopic("orders-created", new StringSerializer(), new StringSerializer());
            var firstWindow = Instant.parse("2026-11-30T12:00:00Z");
            input.pipeInput("one", "45.90", firstWindow.plusSeconds(1));
            input.pipeInput("one", "45.90", firstWindow.plusSeconds(2));
            input.pipeInput("two", "4.10", firstWindow.plusSeconds(4));
            input.pipeInput("three", "5.00", firstWindow.plusSeconds(5));

            var windows = driver.<String, String>getWindowStore("orders-by-five-seconds");
            assertEquals("2|50.00", windows.fetch("orders", firstWindow.toEpochMilli()));
            assertEquals("1|5.00", windows.fetch("orders", firstWindow.plusSeconds(5).toEpochMilli()));
        }
    }
}
