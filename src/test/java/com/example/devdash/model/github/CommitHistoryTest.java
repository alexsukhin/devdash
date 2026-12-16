package com.example.devdash.model.github;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CommitHistoryTest {

    private static Commit commit(String repository, String message, LocalDateTime when) {
        return new Commit(repository, message, when);
    }

    @Test
    void mixesRepositoriesNewestFirstAndCountsDays() {
        LocalDateTime noon = LocalDateTime.of(2025, 3, 1, 12, 0);
        CommitHistory history = new CommitHistory(List.of(
                commit("a/one", "old", noon.minusYears(1)),
                commit("a/one", "middle", noon),
                commit("a/two", "newest\n\ndetails", noon.plusHours(1))), 0);

        assertEquals(List.of("newest", "middle"), history.latest(2).stream().map(Commit::title).toList());
        assertEquals(3, history.latest(50).size());
        assertEquals(Map.of(LocalDate.of(2025, 3, 1), 2), history.countByDay(2025));
        assertEquals(Map.of(), history.countByDay(2023));
    }
}
