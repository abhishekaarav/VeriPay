from app.dto.chat import Explanation, Language
from app.models.account import Assessment

DECISIONS = {
    "ALLOWED": ("The risk check allowed this payment.", "Risk check ne payment allow ki."),
    "FLAGGED": ("The payment was held for review.", "Payment review ke liye hold par rakhi gayi."),
    "BLOCKED": ("The risk check blocked this payment.", "Risk check ne payment block kar di."),
}
SIGNALS = {
    "VELOCITY": ("Several payments were attempted within a minute.", "Ek minute mein kai payments ki koshish hui."),
    "AMOUNT_ANOMALY": ("The amount was much higher than your previous average.",
                       "Amount aapke pehle ke average se kaafi zyada tha."),
    "NEW_DEVICE": ("The device differed from the previous payment.", "Pichhli payment se device alag tha."),
    "LOCATION_JUMP": ("The reported location changed in a short time.", "Kam samay mein reported location badal gayi."),
    "ML_ANOMALY": ("The payment pattern was unusual compared with the local model's simulated examples.",
                   "Local model ke simulated examples ke hisaab se payment ka pattern unusual tha."),
}
REVIEWS = {
    "FALSE_POSITIVE": ("A reviewer later cleared the alert. Check the current transfer status.",
                       "Reviewer ne baad mein alert clear kiya. Ab transfer status check karo."),
    "CONFIRMED_FRAUD": ("A reviewer confirmed the suspicious activity.", "Reviewer ne suspicious activity confirm ki."),
}


def explain(risk: Assessment, language: Language) -> Explanation:
    text = language.text
    parts = [text(*DECISIONS[risk.decision]), f"Risk score {risk.score}/100."]
    if not risk.signals:
        parts.append(text("No unusual signals were recorded.", "Koi unusual signal record nahi hua."))
    for signal in risk.signals:
        parts.append(text(*SIGNALS.get(signal, ("An additional risk signal was recorded.", "Ek aur risk signal mila."))))
    if risk.review in REVIEWS:
        parts.append(text(*REVIEWS[risk.review]))
    return Explanation(**risk.model_dump(), explanation=" ".join(parts))
