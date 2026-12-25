package com.veripay.ai;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class PolicyCatalog {
    record Policy(String topic, String keywords, String english, String hinglish) {}

    private final List<Policy> policies;

    PolicyCatalog(@Value("${veripay.daily-limit}") BigDecimal limit,
                  @Value("${veripay.zone}") ZoneId zone,
                  @Value("${veripay.otp-seconds}") int otpSeconds) {
        String amount = limit.stripTrailingZeros().toPlainString();
        policies = List.of(
                new Policy("refunds", "refund reversal timeline",
                        "A blocked payment returns reserved funds when the block is processed. For a disputed hold, funds return when the refund is approved and posted. Review has no fixed deadline. A failed payment with no debit needs no refund.",
                        "Blocked payment process hote hi reserved paise wapas aate hain. Disputed hold ka refund approval aur posting ke baad milta hai. Review ka fixed time nahi hai. Agar debit nahi hua, toh refund ki zaroorat nahi hai."),
                new Policy("daily-limit", "daily spending limit maximum",
                        "The daily sending limit is INR %s. Pending, flagged and successful payments count. The limit resets at midnight in %s.".formatted(amount, zone),
                        "Roz ki sending limit INR %s hai. Pending, flagged aur successful payments count hote hain. Limit %s ke hisaab se raat 12 baje reset hoti hai.".formatted(amount, zone)),
                new Policy("mpin-reset", "mpin forgot reset otp",
                        "Sign in, request an OTP and verify it. Use the verification ID once to set a new four-digit MPIN before the OTP expires (%d seconds from issue). Never share your MPIN or OTP in chat.".formatted(otpSeconds),
                        "Sign in karke OTP mangao aur verify karo. OTP milne ke %d seconds ke andar verification ID ek baar use karke naya 4-digit MPIN set karo. Chat mein MPIN ya OTP share mat karo.".formatted(otpSeconds)),
                new Policy("fraud-disputes", "fraud dispute chargeback failed",
                        "The sender can open one dispute per flagged, blocked or failed payment. Submit the transaction ID and reason. An admin reviews the ticket. A flagged payment stays on hold until a decision.",
                        "Sender flagged, blocked ya failed payment par ek dispute khol sakta hai. Transaction ID aur wajah do. Admin ticket review karega. Flagged payment decision tak hold par rehti hai."),
                new Policy("bill-splits", "bill split expense share",
                        "The creator is included and their share is already paid. VeriPay divides the bill equally, giving any extra paise in participant order, starting with the creator. Each participant confirms their own payment with an MPIN.",
                        "Bill mein creator bhi shaamil hai aur unka hissa paid hai. Barabar split ke baad bache paise creator se shuru karke list ke order mein baante jaate hain. Har member apna share MPIN se confirm karta hai."),
                new Policy("autopay", "autopay recurring scheduled reminders",
                        "AutoPay sends a reminder once, daily, weekly or monthly. It never debits your wallet automatically. You can cancel an active schedule.",
                        "AutoPay ek baar, roz, har hafte ya har mahine reminder bhejta hai. Wallet se paise apne aap nahi katte. Active schedule cancel kar sakte ho."),
                new Policy("collect", "collect request money decline accept",
                        "A money request can be accepted with an MPIN or declined. Receiving a request alone does not debit your wallet.",
                        "Money request MPIN se accept kar sakte ho ya decline kar sakte ho. Sirf request milne se wallet se paise nahi katte."));
    }

    List<Policy> policies() {
        return policies;
    }
}
