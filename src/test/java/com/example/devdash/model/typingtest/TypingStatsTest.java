package com.example.devdash.model.typingtest;

import com.example.devdash.helper.data.TestDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TypingStatsTest {

    @Test
    void trendFollowsAStraightLine() {
        TypingStats.Trend trend = new TypingStats(List.of(50.0, 52.0, 54.0, 56.0)).trend();
        assertEquals(2, trend.slope(), 1e-9);
        assertEquals(56, trend.at(3), 1e-9);
    }

    @Test
    void outliersAreLeftOutOfTheTrend() {
        TypingStats stats = new TypingStats(List.of(5.0, 50.0, 51.0, 52.0, 53.0, 54.0, 200.0));
        assertTrue(stats.isOutlier(0));
        assertTrue(stats.isOutlier(6));
        assertFalse(stats.isOutlier(3));
        assertEquals(1, stats.trend().firstAttempt());
        assertEquals(5, stats.trend().lastAttempt());
        assertEquals(1, stats.trend().slope(), 1e-9);
    }

    @Test
    void tooFewResultsHaveNoTrend() {
        assertNull(new TypingStats(List.of()).trend());
        assertNull(new TypingStats(List.of(60.0)).trend());
    }

    @Test
    void streakSurvivesUntilADayIsMissed() {
        // Opening the app
        assertEquals(4, TypingTestModel.calculateNewStreak(4, 0, true, false));
        assertEquals(0, TypingTestModel.calculateNewStreak(4, 0, false, false));
        assertEquals(4, TypingTestModel.calculateNewStreak(4, 2, true, false));
        // Finishing a test
        assertEquals(5, TypingTestModel.calculateNewStreak(4, 1, true, true));
        assertEquals(5, TypingTestModel.calculateNewStreak(5, 2, true, true));
        assertEquals(1, TypingTestModel.calculateNewStreak(4, 1, false, true));
    }

    @Test
    void leaderboardKeepsEachAccountsBestForTheSameOptions(@TempDir Path folder) throws Exception {
        try (Connection connection = TestDatabase.create(folder)) {
            TypingTestModel model = new TypingTestModel(connection);
            String time = "2025-09-01 10:00:00";
            model.addSession(1, 10, false, time, time, 60, 100);
            model.addSession(1, 10, false, time, time, 72, 90);
            model.addSession(1, 25, false, time, time, 99, 100);
            model.addSession(1, 10, true, time, time, 98, 100);

            assertEquals(4, model.getSessions(1).size());
            List<TypingSession> best = model.getQuickestSessions(10, false);
            assertEquals(1, best.size());
            assertEquals(72, best.get(0).getWpm());
        }
    }
}
