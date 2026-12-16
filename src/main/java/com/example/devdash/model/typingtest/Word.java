package com.example.devdash.model.typingtest;

/**
 * Represents a single word in the typing test and what has been typed for it.
 *
 * Author: Alexander Sukhin
 * Version: 18/08/2025
 */
public class Word {

    private final String target;
    private String typed = "";

    /**
     * Constructs a Word object with the specified target.
     *
     * @param target The word the user should type
     */
    public Word(String target) {
        this.target = target;
    }

    public void appendChar(char c) {
        typed += c;
    }

    public void removeChar() {
        if (!typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
    }

    /** @return Length of the target word */
    public int getLength() {
        return target.length();
    }

    public String getTarget() {
        return target;
    }

    public String getTyped() {
        return typed;
    }

    /**
     * Checks if the typed word matches the target word exactly.
     *
     * @return True if the typed word is correct, false otherwise
     */
    public boolean isCorrect() {
        return typed.equals(target);
    }
}
