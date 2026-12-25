package com.veripay.ai;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class FraudExplainer {
    record Explanation(UUID transactionId, AccountClient.Decision decision, int score,
                       List<String> signals, String review, String explanation) {}

    private final AccountClient client;

    FraudExplainer(AccountClient client) {
        this.client = client;
    }

    Explanation explain(UUID id, String token, Language language) {
        var risk = client.assessment(token, id);
        return new Explanation(id, risk.decision(), risk.score(), risk.signals(), risk.review(), describe(risk, language));
    }

    static String describe(AccountClient.Assessment risk, Language language) {
        String outcome = switch (risk.decision()) {
            case ALLOWED -> language.text("The risk check allowed this payment.", "Risk check ne payment allow ki.");
            case FLAGGED -> language.text("The payment was held for review.", "Payment review ke liye hold par rakhi gayi.");
            case BLOCKED -> language.text("The risk check blocked this payment.", "Risk check ne payment block kar di.");
        };
        StringBuilder result = new StringBuilder(outcome).append(" Risk score ")
                .append(risk.score()).append("/100.");
        if (risk.signals().isEmpty()) {
            result.append(language.text(" No unusual signals were recorded.", " Koi unusual signal record nahi hua."));
        }
        for (String signal : risk.signals()) {
            result.append(" ").append(switch (signal) {
                case "VELOCITY" -> language.text("Several payments were attempted within a minute.",
                        "Ek minute mein kai payments ki koshish hui.");
                case "AMOUNT_ANOMALY" -> language.text("The amount was much higher than your previous average.",
                        "Amount aapke pehle ke average se kaafi zyada tha.");
                case "NEW_DEVICE" -> language.text("The device differed from the previous payment.",
                        "Pichhli payment se device alag tha.");
                case "LOCATION_JUMP" -> language.text("The reported location changed in a short time.",
                        "Kam samay mein reported location badal gayi.");
                default -> language.text("An additional risk signal was recorded.", "Ek aur risk signal mila.");
            });
        }
        if ("FALSE_POSITIVE".equals(risk.review())) {
            result.append(language.text(" A reviewer later cleared the alert. Check the current transfer status.",
                    " Reviewer ne baad mein alert clear kiya. Ab transfer status check karo."));
        } else if ("CONFIRMED_FRAUD".equals(risk.review())) {
            result.append(language.text(" A reviewer confirmed the suspicious activity.",
                    " Reviewer ne suspicious activity confirm ki."));
        }
        return result.toString();
    }
}
