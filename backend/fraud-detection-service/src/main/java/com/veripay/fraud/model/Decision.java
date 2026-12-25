package com.veripay.fraud.model;

public enum Decision {
    ALLOWED, FLAGGED, BLOCKED;

    public static Decision at(int score) {
        return score >= 75 ? BLOCKED : score >= 40 ? FLAGGED : ALLOWED;
    }
}
