import re
import unicodedata

CONCEPTS = (
    ("refund", "refunds", "refunded", "reversal", "reversed", "reverse", "wapas", "vaapas", "return"),
    ("limit", "limits", "cap", "maximum", "spending", "daily", "roz", "rozana", "seema"),
    ("mpin", "pin", "passcode", "reset", "forgot", "forgotten", "bhool", "bhul"),
    ("otp", "verification", "verify"),
    ("fraud", "scam", "suspicious", "flagged", "blocked", "flag", "dhokha", "risk"),
    ("dispute", "disputes", "chargeback", "complaint", "report", "shikayat", "ticket"),
    ("split", "splits", "splitting", "share", "shares", "divide", "group", "baant", "baatna"),
    ("autopay", "recurring", "schedule", "scheduled", "reminder", "reminders", "automatic"),
    ("timeline", "timelines", "time", "days", "kab", "din", "samay"),
    ("bill", "bills", "expense", "expenses", "hissa"),
    ("failed", "failure", "fail", "unsuccessful"),
    ("collect", "request", "requests", "decline", "accept"),
)
INDEX = {word: i for i, words in enumerate(CONCEPTS) for word in words}


def normalize(text: str) -> str:
    clean = unicodedata.normalize("NFKC", text).lower()
    clean = re.sub(r"\bauto[ -]+pay\b", "autopay", clean)
    clean = re.sub(r"\bm[ -]+pin\b", "mpin", clean)
    return re.sub("[^a-z0-9]+", " ", clean).strip()


def embed(text: str) -> str | None:
    vector = ["0"] * 256
    matched = False
    for word in normalize(text).split():
        if word in INDEX:
            vector[INDEX[word]] = "1"
            matched = True
        if len(word) >= 4:
            code = 0
            for char in word:
                code = (31 * code + ord(char)) & 0xFFFFFFFF
            if code >= 2**31:
                code -= 2**32
            vector[32 + code % 224] = "0.12"
    return "[" + ",".join(vector) + "]" if matched else None
