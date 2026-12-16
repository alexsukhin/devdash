package com.example.devdash.model.github;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Commits gathered from one or more repositories, newest first.
 */
public class CommitHistory {

    private final List<Commit> commits;
    private final int unreadable;

    /**
     * @param commits    Commits in any order
     * @param unreadable Number of repositories that could not be read
     */
    public CommitHistory(List<Commit> commits, int unreadable) {
        this.commits = commits.stream().sorted(Comparator.comparing(Commit::committedAt).reversed()).toList();
        this.unreadable = unreadable;
    }

    public List<Commit> latest(int limit) {
        return commits.subList(0, Math.min(limit, commits.size()));
    }

    /**
     * @return Number of commits on each day of a year that has any
     */
    public Map<LocalDate, Integer> countByDay(int year) {
        return commits.stream()
                .map(commit -> commit.committedAt().toLocalDate())
                .filter(day -> day.getYear() == year)
                .collect(Collectors.toMap(day -> day, day -> 1, Integer::sum));
    }

    public int getUnreadable() {
        return unreadable;
    }
}
