from dataclasses import dataclass

from app.core.config import Settings


@dataclass(frozen=True)
class Policy:
    topic: str
    keywords: str
    english: str
    hinglish: str


def catalog(settings: Settings) -> list[Policy]:
    amount = format(settings.daily_limit.normalize(), "f")
    return [
        Policy("refunds", "refund reversal timeline",
            "A blocked payment returns reserved funds when the block is processed. For a disputed hold, funds "
            "return when the refund is approved and posted. Review has no fixed deadline. A failed payment "
            "with no debit needs no refund.",
            "Blocked payment process hote hi reserved paise wapas aate hain. Disputed hold ka refund approval "
            "aur posting ke baad milta hai. Review ka fixed time nahi hai. Agar debit nahi hua, toh refund ki "
            "zaroorat nahi hai."),
        Policy("daily-limit", "daily spending limit maximum",
            f"The daily sending limit is INR {amount}. Pending, flagged and successful payments count. The "
            f"limit resets at midnight in {settings.zone}.",
            f"Roz ki sending limit INR {amount} hai. Pending, flagged aur successful payments count hote hain. "
            f"Limit {settings.zone} ke hisaab se raat 12 baje reset hoti hai."),
        Policy("mpin-reset", "mpin forgot reset otp",
            "Sign in, request an OTP and verify it. Use the verification ID once to set a new four-digit MPIN "
            f"before the OTP expires ({settings.otp_seconds} seconds from issue). Never share your MPIN or OTP "
            "in chat.",
            f"Sign in karke OTP mangao aur verify karo. OTP milne ke {settings.otp_seconds} seconds ke andar "
            "verification ID ek baar use karke naya 4-digit MPIN set karo. Chat mein MPIN ya OTP share mat "
            "karo."),
        Policy("fraud-disputes", "fraud dispute chargeback failed",
            "The sender can open one dispute per flagged, blocked or failed payment. Submit the transaction ID "
            "and reason. An admin reviews the ticket. A flagged payment stays on hold until a decision.",
            "Sender flagged, blocked ya failed payment par ek dispute khol sakta hai. Transaction ID aur wajah "
            "do. Admin ticket review karega. Flagged payment decision tak hold par rehti hai."),
        Policy("bill-splits", "bill split expense share",
            "The creator is included and their share is already paid. VeriPay divides the bill equally, giving "
            "any extra paise in participant order, starting with the creator. Each participant confirms their "
            "own payment with an MPIN.",
            "Bill mein creator bhi shaamil hai aur unka hissa paid hai. Barabar split ke baad bache paise "
            "creator se shuru karke list ke order mein baante jaate hain. Har member apna share MPIN se "
            "confirm karta hai."),
        Policy("autopay", "autopay recurring scheduled reminders",
            "AutoPay sends a reminder once, daily, weekly or monthly. It never debits your wallet "
            "automatically. You can cancel an active schedule.",
            "AutoPay ek baar, roz, har hafte ya har mahine reminder bhejta hai. Wallet se paise apne aap nahi "
            "katte. Active schedule cancel kar sakte ho."),
        Policy("collect", "collect request money decline accept",
            "A money request can be accepted with an MPIN or declined. Receiving a request alone does not "
            "debit your wallet.",
            "Money request MPIN se accept kar sakte ho ya decline kar sakte ho. Sirf request milne se wallet "
            "se paise nahi katte."),
    ]
