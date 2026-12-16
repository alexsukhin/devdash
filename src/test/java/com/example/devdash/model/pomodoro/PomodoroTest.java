package com.example.devdash.model.pomodoro;

import com.example.devdash.helper.data.TestDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PomodoroTest {

    @Test
    void countsDownAndStopsAtZero() {
        PomodoroTimer timer = new PomodoroTimer(1);
        assertEquals("01:00", timer.getCurrentTime());
        timer.oneSecondPassed();
        assertEquals("00:59", timer.getCurrentTime());
        assertEquals(1, timer.getElapsedSeconds());
        assertEquals(1 / 60.0, timer.getProgress(), 1e-9);
        for (int i = 0; i < 100; i++) timer.oneSecondPassed();
        assertTrue(timer.isFinished());
        assertEquals("00:00", timer.getCurrentTime());
        assertEquals(60, timer.getElapsedSeconds());
    }

    @Test
    void newLengthAppliesAfterReset() {
        PomodoroTimer timer = new PomodoroTimer(25);
        timer.setMinuteLength(5);
        timer.reset();
        assertEquals("05:00", timer.getCurrentTime());
        assertEquals(0, timer.getElapsedSeconds());
    }

    @Test
    void todaysTotalUsesTheLocalDay(@TempDir Path folder) throws Exception {
        try (Connection connection = TestDatabase.create(folder)) {
            PomodoroModel model = new PomodoroModel(connection);
            LocalDate today = LocalDate.now();
            for (String start : new String[]{today + " 00:01:00", today + " 23:59:00", today.minusDays(1) + " 23:59:00"}) {
                model.endSession(model.startSession(1, start), start, 600, true);
            }
            assertEquals(1200, model.getTodayTotalDuration(1));
        }
    }
}
