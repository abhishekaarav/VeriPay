package com.veripay.payments.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.veripay.payments.model.Event;
import java.util.concurrent.TimeUnit;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventBus {
    public static final String PAYMENTS = "payment-events";
    public static final String FRAUD = "fraud-events";
    public static final String ALERTS = "fraud-alerts";
    private final ObjectMapper mapper;
    private final KafkaTemplate<String, String> kafka;

    public EventBus(ObjectMapper mapper, KafkaTemplate<String, String> kafka) {
        this.mapper = mapper;
        this.kafka = kafka;
    }

    public String encode(Event event) {
        try {
            return mapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Cannot serialize event", ex);
        }
    }

    public Event decode(String payload, String topic) {
        try {
            Event event = mapper.readValue(payload, Event.class);
            if (event == null || event.fraud() != FRAUD.equals(topic)) {
                throw new IllegalArgumentException("Unexpected event type");
            }
            return event;
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Malformed event", ex);
        }
    }

    public void publish(String topic, Event event) {
        try {
            kafka.send(topic, event.senderId().toString(), encode(event)).get(12, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted publishing event", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("Kafka did not acknowledge event " + event.id(), ex);
        }
    }
}
