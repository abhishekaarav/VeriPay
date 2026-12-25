package com.veripay.ai;

import java.util.regex.Pattern;

enum Language {
    ENGLISH, HINGLISH;

    private static final Pattern HINDI = Pattern.compile(
            "(?i)\\b(kya|kab|kitn[iea]|ky[au]n?|kyu|kyun|kaise|mera|meri|mere|mujhe|maine|hai|hain|hoga|hogi|"
                    + "batao|bataiye|dikhao|paisa|paise|wapas|bhool|gaya|karu|karun|karo|hua|nahi|ka|ki|ke|aur)\\b");

    static Language choose(String message, Language requested) {
        if (requested != null) {
            return requested;
        }
        return HINDI.matcher(message).find() ? HINGLISH : ENGLISH;
    }

    String text(String english, String hinglish) {
        return this == HINGLISH ? hinglish : english;
    }
}
