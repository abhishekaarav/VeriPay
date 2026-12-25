package com.veripay.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.veripay.notification.model.Notice;
import com.veripay.notification.repository.NoticeRepository;
import com.veripay.payments.model.Event;
import com.veripay.payments.service.EventBus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    private final NoticeRepository inbox = mock(NoticeRepository.class);
    private final MockDelivery delivery = mock(MockDelivery.class);
    private final EventBus events = new EventBus(new ObjectMapper().findAndRegisterModules(), null);
    private final NotificationService service = new NotificationService(inbox, null, delivery, events, Clock.systemUTC());
    private final UUID sender = UUID.randomUUID();
    private final UUID recipient = UUID.randomUUID();

    private Event event(Event.Kind kind) {
        return new Event(UUID.randomUUID(), kind, UUID.randomUUID(), sender, recipient,
                new BigDecimal("42.60"), null, null, Instant.now());
    }

    @Test
    void successCreatesDistinctSenderAndRecipientNotices() {
        var event = event(Event.Kind.PAYMENT_SUCCEEDED);
        service.receive(events.encode(event), EventBus.PAYMENTS);
        var captured = ArgumentCaptor.forClass(Notice.class);
        verify(inbox, times(2)).insert(captured.capture());
        assertThat(captured.getAllValues()).extracting(Notice::userId).containsExactly(sender, recipient);
        assertThat(captured.getAllValues()).extracting(Notice::type).containsExactly("PAYMENT_SUCCEEDED", "MONEY_RECEIVED");
        verify(delivery, times(2)).deliver(any());
    }

    @ParameterizedTest
    @EnumSource(value = Event.Kind.class, names = {"PAYMENT_FAILED", "SPLIT_CREATED", "COLLECT_REQUESTED",
            "FRAUD_BLOCKED", "FRAUD_FLAGGED", "AUTOPAY_REMINDER", "DISPUTE_APPROVED"})
    void directsOneMessageToCorrectUser(Event.Kind kind) {
        var event = event(kind);
        service.notifyUsers(event);
        var notice = ArgumentCaptor.forClass(Notice.class);
        verify(inbox).insert(notice.capture());
        boolean incoming = kind == Event.Kind.SPLIT_CREATED || kind == Event.Kind.COLLECT_REQUESTED;
        assertThat(notice.getValue().userId()).isEqualTo(incoming ? recipient : sender);
        assertThat(notice.getValue().readAt()).isNull();
        verify(delivery).deliver(notice.getValue());
    }

    @Test
    void duplicateDoesNotTriggerAnotherDelivery() {
        when(inbox.insert(any(Notice.class))).thenThrow(new DuplicateKeyException("replayed"));
        service.notifyUsers(event(Event.Kind.PAYMENT_FAILED));
        verifyNoInteractions(delivery);
    }

    @Test
    void poisonPayloadRaisesErrorForDeadLetterHandler() {
        assertThatThrownBy(() -> service.receive("not-json", EventBus.PAYMENTS)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(inbox, delivery);
    }
}
