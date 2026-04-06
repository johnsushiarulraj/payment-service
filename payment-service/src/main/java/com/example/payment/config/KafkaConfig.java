package com.example.payment.config;

import com.example.payment.event.PaymentItemCreatedEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.function.Consumer;
import java.util.function.Supplier;

@Configuration
public class KafkaConfig {

    @Bean
    public Supplier<PaymentItemCreatedEvent> paymentEventSupplier() {
        return () -> null;
    }

    @Bean
    public Consumer<PaymentItemCreatedEvent> paymentEventConsumer() {
        return event -> {
            if (event != null) {
                org.slf4j.LoggerFactory.getLogger(KafkaConfig.class)
                    .info("Received template event: eventId={} itemId={}", event.getEventId(), event.getItemId());
            }
        };
    }
}
