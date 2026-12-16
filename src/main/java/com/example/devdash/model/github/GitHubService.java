package com.example.devdash.model.github;

import org.kohsuke.github.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Reads repositories and commits from GitHub.
 * Every method, including the constructor, uses the network, so call them off the UI thread.
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public class GitHubService {

    private static final int MAX_COMMITS = 5000;

    private final GHMyself account;
    private final Map<String, GHRepository> repositories;

    /**
     * Connects with a personal access token.
     *
     * @throws IOException If GitHub cannot be reached or rejects the token
     */
    public GitHubService(String accessToken) throws IOException {
        account = GitHub.connectUsingOAuth(accessToken).getMyself();
        repositories = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (GHRepository repository : account.getAllRepositories().values()) {
            repositories.put(repository.getFullName(), repository);
        }
    }

    public String getUsername() {
        return account.getLogin();
    }

    public List<String> getRepositoryNames() {
        return List.copyOf(repositories.keySet());
    }

    /**
     * Reads commits from one repository or all of them.
     * An empty or forbidden repository is skipped and counted, not treated as a failure.
     *
     * @param repository Full name, or null for every repository
     * @param start      First day to include
     * @param end        Last day to include
     * @throws IOException If nothing at all could be read
     */
    public CommitHistory fetchCommits(String repository, LocalDate start, LocalDate end) throws IOException {
        Collection<GHRepository> wanted = repository == null
                ? repositories.values() : List.of(repositories.get(repository));
        List<Commit> commits = new ArrayList<>();
        int failed = 0;
        Exception lastFailure = null;

        for (GHRepository repo : wanted) {
            if (Thread.currentThread().isInterrupted() || commits.size() >= MAX_COMMITS) break;
            if (repo.getSize() == 0) continue; // GitHub answers with an error for an empty repository
            try {
                PagedIterable<GHCommit> found = repo.queryCommits().since(startOf(start)).until(startOf(end.plusDays(1))).pageSize(100).list();
                for (GHCommit commit : found) {
                    if (commits.size() >= MAX_COMMITS) break;
                    commits.add(new Commit(repo.getFullName(), commit.getCommitShortInfo().getMessage(),
                            LocalDateTime.ofInstant(commit.getCommitDate().toInstant(), ZoneId.systemDefault())));
                }
            } catch (IOException | GHException e) {
                failed++;
                lastFailure = e;
            }
        }
        if (failed > 0 && failed == wanted.size()) throw new IOException("No repository could be read", lastFailure);
        return new CommitHistory(commits, failed);
    }

    private static Date startOf(LocalDate day) {
        return Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
