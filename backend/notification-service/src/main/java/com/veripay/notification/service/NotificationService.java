package com.veripay.notification.service;

import com.veripay.notification.model.Notice;
import com.veripay.notification.repository.NoticeRepository;
import com.veripay.payments.exception.ApiError;
import com.veripay.payments.model.Event;
import com.veripay.payments.service.EventBus;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NoticeRepository notices;
    private final MongoTemplate mongo;
    private final MockDelivery mock;
    private final EventBus events;
    private final Clock clock;

    public NotificationService(NoticeRepository notices, MongoTemplate mongo, MockDelivery mock, EventBus events, Clock clock) {
        this.notices = notices;
        this.mongo = mongo;
        this.mock = mock;
        this.events = events;
        this.clock = clock;
    }

    @KafkaListener(topics = {EventBus.PAYMENTS, EventBus.FRAUD})
    public void receive(String value, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        notifyUsers(events.decode(value, topic));
    }

    public void notifyUsers(Event event) {
        String money = "INR " + event.amount().toPlainString();
        UUID from = event.senderId();
        UUID to = event.recipientId();
        switch (event.kind()) {
            case PAYMENT_SUCCEEDED -> {
                send(event, from, "PAYMENT_SUCCEEDED", "Payment of " + money + " succeeded.");
                send(event, to, "MONEY_RECEIVED", "You received " + money + ".");
            }
            case PAYMENT_FAILED -> send(event, from, "PAYMENT_FAILED", "Payment of " + money + " failed.");
            case PAYMENT_REFUNDED -> send(event, from, "PAYMENT_REFUNDED", money + " was refunded.");
            case SPLIT_CREATED -> send(event, to, "BILL_SPLIT", "Your bill share is " + money + ".");
            case COLLECT_REQUESTED -> send(event, to, "COLLECT_REQUEST", "You received a request for " + money + ".");
            case COLLECT_DECLINED -> send(event, from, "COLLECT_DECLINED", "Your request for " + money + " was declined.");
            case AUTOPAY_REMINDER -> send(event, from, "AUTOPAY_REMINDER", money + " is due. No money was debited.");
            case DISPUTE_OPENED -> send(event, from, "DISPUTE_OPENED", "Your dispute was opened.");
            case DISPUTE_APPROVED -> send(event, from, "DISPUTE_APPROVED", "Your dispute was approved.");
            case DISPUTE_REJECTED -> send(event, from, "DISPUTE_REJECTED", "Your dispute was rejected.");
            case FRAUD_FLAGGED -> send(event, from, "FRAUD_ALERT", "Payment of " + money + " is under review.");
            case FRAUD_BLOCKED -> send(event, from, "FRAUD_ALERT", "Payment of " + money + " was blocked.");
            case FRAUD_CLEARED -> send(event, from, "REVIEW_CLEARED", "Review found no fraud. Check payment status.");
            case FRAUD_CONFIRMED -> send(event, from, "FRAUD_ALERT", "A reviewer confirmed suspicious activity.");
            case FRAUD_ALLOWED, PAYMENT_PENDING -> {}
        }
    }

    private void send(Event event, UUID user, String type, String message) {
        var notice = new Notice(event.id() + "-" + user, user, event.referenceId(), type, message, event.occurredAt(), null);
        try {
            notices.insert(notice);
        } catch (DuplicateKeyException replay) {
            return;
        }
        mock.deliver(notice);
    }

    public List<Notice> list(UUID user, int page, int size) {
        return notices.findByUserIdOrderByCreatedAtDesc(user, PageRequest.of(page, size));
    }

    public void markRead(UUID user, String id) {
        var owned = Query.query(Criteria.where("id").is(id).and("userId").is(user));
        if (mongo.updateFirst(owned, Update.update("readAt", clock.instant()), Notice.class).getMatchedCount() == 0) {
            throw ApiError.missing();
        }
    }
}
