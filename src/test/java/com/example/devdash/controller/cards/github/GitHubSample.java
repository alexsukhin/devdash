package com.example.devdash.controller.cards.github;

import com.example.devdash.controller.DashboardController;
import com.example.devdash.model.github.Commit;
import com.example.devdash.model.github.CommitHistory;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Fills the GitHub panel with made-up commits for screenshots. */
public final class GitHubSample {

    private static final String[] TITLES = {"Add an index for title search", "Show a message when nothing matches",
            "Move search into its own page", "Update the sample data", "Fix a typo in the setup guide", "Cache the thumbnails"};

    private GitHubSample() {
    }

    public static void fill(DashboardController dashboard) throws Exception {
        var field = DashboardController.class.getDeclaredField("cards");
        field.setAccessible(true);
        for (Object card : (List<?>) field.get(dashboard)) {
            if (!(card instanceof GitHubCardController github)) continue;
            github.showAccount("sam-lee", List.of("sam-lee/film-search", "sam-lee/notes"));
            github.showCommits(new CommitHistory(commits(), 0));
        }
    }

    private static List<Commit> commits() {
        Random random = new Random(7);
        List<Commit> commits = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (LocalDate day = today.withDayOfYear(1); !day.isAfter(today); day = day.plusDays(1)) {
            boolean weekend = day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;
            double busy = (Math.sin(day.getDayOfYear() / 19.0) + 1.1) * (weekend ? 1 : 3);
            int count = (int) Math.max(0, busy + random.nextGaussian() * 2.5 - 1);
            for (int i = 0; i < count; i++) {
                commits.add(new Commit(random.nextInt(4) == 0 ? "sam-lee/notes" : "sam-lee/film-search",
                        TITLES[random.nextInt(TITLES.length)], day.atTime(9 + i % 12, random.nextInt(60))));
            }
        }
        return commits;
    }
}
