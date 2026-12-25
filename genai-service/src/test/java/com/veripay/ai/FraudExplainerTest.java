package com.veripay.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.veripay.payments.ApiError;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FraudExplainerTest {
    private final AccountClient client = mock(AccountClient.class);
    private final FraudExplainer explainer = new FraudExplainer(client);
    private final UUID id = UUID.randomUUID();

    @ParameterizedTest
    @CsvSource({"ALLOWED,0,allowed,No unusual", "FLAGGED,40,held for review,previous average",
            "BLOCKED,90,blocked,previous average"})
    void explainsRecordedDecision(AccountClient.Decision decision, int score, String outcome, String detail) {
        List<String> signals = score == 0 ? List.of() : List.of("AMOUNT_ANOMALY");
        when(client.assessment("access", id)).thenReturn(new AccountClient.Assessment(id, decision, score, signals, null));

        var reply = explainer.explain(id, "access", Language.ENGLISH);

        assertThat(reply.transactionId()).isEqualTo(id);
        assertThat(reply.decision()).isEqualTo(decision);
        assertThat(reply.signals()).isEqualTo(signals);
        assertThat(reply.explanation()).contains(outcome, score + "/100", detail);
    }

    @Test
    void explainsDeviceLocationAndVelocityInHinglishAndKeepsLaterReviewSeparate() {
        var risk = new AccountClient.Assessment(id, AccountClient.Decision.BLOCKED, 85,
                List.of("NEW_DEVICE", "LOCATION_JUMP", "VELOCITY"), "FALSE_POSITIVE");
        assertThat(FraudExplainer.describe(risk, Language.HINGLISH))
                .contains("block kar di", "device alag", "location badal", "Ek minute", "alert clear");
    }

    @Test
    void doesNotGuessWhenTheCallerHasNoAssessment() {
        var error = ApiError.missing();
        when(client.assessment("access", id)).thenThrow(error);
        assertThatThrownBy(() -> explainer.explain(id, "access", Language.ENGLISH)).isSameAs(error);
    }
}
