package com.example.devdash.model.typingtest;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class TypingTestTest {

    private static TypingTest start(int words, boolean punctuation) {
        TypingTest test = new TypingTest();
        test.reset(words, punctuation);
        return test;
    }

    private static void type(TypingTest test, String text) {
        for (char c : text.toCharArray()) test.typeChar(c);
    }

    private static String text(TypingTest test) {
        return String.join(" ", Arrays.stream(test.getWords()).map(Word::getTarget).toList());
    }

    @Test
    void typingEverythingRightFinishesOnTheLastLetter() {
        TypingTest test = start(10, true);
        String text = text(test);
        type(test, text.substring(0, text.length() - 1));
        assertFalse(test.isFinished());
        type(test, text.substring(text.length() - 1));
        assertTrue(test.isFinished());
        assertEquals(100, test.getAccuracyPercent());
    }

    @Test
    void resultStaysTheSameAfterFinishing() throws Exception {
        TypingTest test = start(10, false);
        type(test, text(test));
        LocalDateTime end = test.getEndTime();
        double seconds = test.getElapsedSeconds();
        Thread.sleep(30);
        type(test, "more");
        assertEquals(end, test.getEndTime());
        assertEquals(seconds, test.getElapsedSeconds());
    }

    @Test
    void wrongWordCountsAgainstAccuracyAndCanBeCorrected() {
        TypingTest test = start(10, false);
        String[] words = text(test).split(" ");
        type(test, "#\b" + words[0] + " "); // corrected with backspace
        type(test, "# ");                    // left wrong
        for (int i = 2; i < 10; i++) type(test, words[i] + (i < 9 ? " " : ""));
        assertTrue(test.isFinished());
        assertEquals(90, test.getAccuracyPercent(), 0.001);
    }

    @Test
    void controlKeysAndLeadingSpacesAreIgnored() {
        TypingTest test = start(10, false);
        type(test, " \r\t\u001b");
        assertNull(test.getStartTime());
        assertEquals(0, test.getCurrentWordIndex());
        type(test, "a\r\t");
        assertEquals("a", test.getCurrentWord().getTyped());
        assertNotNull(test.getStartTime());
    }

    @Test
    void resetStartsANewTest() {
        TypingTest test = start(10, false);
        type(test, "abc");
        test.reset(25, true);
        assertEquals(25, test.getWords().length);
        assertTrue(test.hasPunctuation());
        assertNull(test.getStartTime());
        assertEquals(0, test.getWPM());
    }
}
