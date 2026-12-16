package com.example.devdash.controller.cards.github;

import com.example.devdash.controller.cards.DashboardCard;
import com.example.devdash.helper.data.Session;
import com.example.devdash.helper.ui.Dialogs;
import com.example.devdash.model.auth.LoginModel;
import com.example.devdash.model.auth.User;
import com.example.devdash.model.github.Commit;
import com.example.devdash.model.github.CommitHistory;
import com.example.devdash.model.github.GitHubService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kohsuke.github.HttpException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Controller for the GitHub panel. All requests run on one background thread.
 *
 * Author: Alexander Sukhin
 * Version: 04/08/2025
 */
public class GitHubCardController implements DashboardCard {

    private static final String ALL_REPOSITORIES = "All repositories";
    private static final int YEARS = 4;
    private static final int COMMITS_SHOWN = 50;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM yyyy");

    @FXML private VBox rootNode;
    @FXML private Label account;
    @FXML private Button linkButton;
    @FXML private VBox messagePane;
    @FXML private Label message;
    @FXML private Button messageButton;
    @FXML private VBox content;
    @FXML private ComboBox<String> repository;
    @FXML private DatePicker startDate;
    @FXML private DatePicker endDate;
    @FXML private VBox commitList;
    @FXML private Label yearSummary;
    @FXML private VBox yearButtons;
    @FXML private GridPane heatmapGrid;

    private final User user = Session.getInstance().getUser();
    private final ToggleGroup years = new ToggleGroup();
    private final ExecutorService background = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "github");
        thread.setDaemon(true);
        return thread;
    });

    private CommitHeatmap heatmap;
    private GitHubService service;
    private CommitHistory history = new CommitHistory(List.of(), 0);
    private int latestRequest; // answers to older requests are ignored

    @FXML
    public void initialize() {
        heatmap = new CommitHeatmap(heatmapGrid);
        int thisYear = LocalDate.now().getYear();
        for (int year = thisYear; year > thisYear - YEARS; year--) {
            ToggleButton button = new ToggleButton(String.valueOf(year));
            button.getStyleClass().add("year-button");
            button.setUserData(year);
            button.setToggleGroup(years);
            yearButtons.getChildren().add(button);
        }
        years.selectToggle(years.getToggles().get(0));
        showYear();
        years.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) years.selectToggle(old);
            else showYear();
        });

        String token = user.getAccessToken();
        if (token == null || token.isBlank()) showUnlinked();
        else connect(token);
    }

    private void showUnlinked() {
        account.setText("Status: not linked");
        history = new CommitHistory(List.of(), 0);
        showYear();
        linkButton.setText("[Link GitHub]");
        linkButton.setOnAction(e -> askForToken());
        showMessage("Link GitHub to list your latest commits here and fill in the year below.", null, () -> { });
    }

    private void showMessage(String text, String action, Runnable onAction) {
        message.setText(text);
        messageButton.setVisible(action != null);
        messageButton.setText(action);
        messageButton.setOnAction(e -> onAction.run());
        messagePane.setVisible(true);
        content.setVisible(false);
        yearSummary.setVisible(false);
    }

    private void askForToken() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Link GitHub");
        dialog.setHeaderText(dialog.getTitle());
        PasswordField token = new PasswordField();
        Label help = new Label("Create one under Developer settings on GitHub, with read access to your repositories. DevDash keeps it on this computer.");
        help.setWrapText(true);
        help.setPrefWidth(300);
        help.getStyleClass().add("dim");
        GridPane grid = new GridPane();
        grid.getStyleClass().add("form");
        grid.addRow(0, new Label("Personal access token"), token);
        grid.add(help, 1, 1);
        dialog.getDialogPane().setContent(grid);
        ButtonType link = new ButtonType("Link", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(link, ButtonType.CANCEL);
        Dialogs.style(dialog);
        dialog.setOnShown(e -> token.requestFocus());

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == link && !token.getText().isBlank()) {
            connect(token.getText().trim());
        }
    }

    /**
     * Connects and, once GitHub has accepted the token, saves it.
     */
    private void connect(String token) {
        showMessage("Connecting to GitHub...", null, () -> { });
        run(() -> new GitHubService(token), connected -> {
            service = connected;
            boolean isSaved = true;
            if (!token.equals(user.getAccessToken())) {
                isSaved = LoginModel.getInstance().setGitHubAccessToken(token, user.getID());
                user.setAccessToken(token);
            }
            showAccount(connected.getUsername(), connected.getRepositoryNames());
            if (!isSaved) account.setText(account.getText() + " until you log out");
            loadCommits();
        }, error -> {
            boolean rejected = error instanceof HttpException http && http.getResponseCode() == 401;
            if (rejected) showMessage("GitHub did not accept that token. It may have expired.", "Use another token", this::askForToken);
            else showMessage("GitHub could not be reached.", "Try again", () -> connect(token));
        });
    }

    void showAccount(String username, List<String> repositoryNames) {
        account.setText("Linked as " + username);
        yearSummary.setVisible(true);
        linkButton.setText("[Unlink GitHub]");
        linkButton.setOnAction(e -> unlink());
        repository.getItems().setAll(ALL_REPOSITORIES);
        repository.getItems().addAll(repositoryNames);
        repository.setValue(ALL_REPOSITORIES);
    }

    private void unlink() {
        latestRequest++;
        LoginModel.getInstance().setGitHubAccessToken(null, user.getID());
        user.setAccessToken(null);
        service = null;
        showUnlinked();
    }

    @FXML
    private void loadCommits() {
        if (service == null) return;
        LocalDate today = LocalDate.now();
        LocalDate start = startDate.getValue() != null ? startDate.getValue() : LocalDate.of(today.getYear() - YEARS + 1, 1, 1);
        LocalDate end = endDate.getValue() != null ? endDate.getValue() : today;
        if (end.isBefore(start)) {
            showNote("The end date is before the start date.");
            return;
        }
        String name = ALL_REPOSITORIES.equals(repository.getValue()) ? null : repository.getValue();
        GitHubService source = service;

        messagePane.setVisible(false);
        content.setVisible(true);
        showNote("Loading commits...");
        run(() -> source.fetchCommits(name, start, end), this::showCommits,
                error -> showNote("The commits could not be loaded. Choose Apply to try again."));
    }

    void showCommits(CommitHistory commits) {
        messagePane.setVisible(false);
        content.setVisible(true);
        history = commits;
        commitList.getChildren().clear();
        for (Commit commit : commits.latest(COMMITS_SHOWN)) commitList.getChildren().add(createRow(commit));
        if (commitList.getChildren().isEmpty()) showNote("No commits in this period.");
        if (commits.getUnreadable() > 0) {
            Label note = new Label("Repositories that could not be read: " + commits.getUnreadable());
            note.getStyleClass().addAll("dim", "commit");
            commitList.getChildren().add(note);
        }
        showYear();
    }

    private void showNote(String text) {
        Label note = new Label(text);
        note.getStyleClass().addAll("dim", "commit");
        commitList.getChildren().setAll(note);
    }

    private static Node createRow(Commit commit) {
        Label title = new Label(commit.title());
        title.setMaxWidth(Double.MAX_VALUE);
        title.setMinWidth(0);
        HBox.setHgrow(title, Priority.ALWAYS);
        Label source = new Label(commit.repository().replaceFirst(".*/", "") + ", " + commit.committedAt().format(WHEN));
        source.getStyleClass().add("dim");
        source.setMinWidth(Label.USE_PREF_SIZE);
        HBox row = new HBox(title, source);
        row.getStyleClass().add("commit");
        return row;
    }

    private void showYear() {
        int year = (int) years.getSelectedToggle().getUserData();
        Map<LocalDate, Integer> counts = history.countByDay(year);
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        yearSummary.setText(total + (total == 1 ? " commit in " : " commits in ") + year);
        heatmap.show(counts, year);
    }

    private <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<Exception> onFailure) {
        int request = ++latestRequest;
        background.submit(() -> {
            try {
                T result = work.call();
                Platform.runLater(() -> {
                    if (request == latestRequest) onSuccess.accept(result);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (request == latestRequest) onFailure.accept(e);
                });
            }
        });
    }

    @Override
    public void close() {
        latestRequest++;
        background.shutdownNow();
    }

    @Override
    public Node getView() {
        return rootNode;
    }
}
