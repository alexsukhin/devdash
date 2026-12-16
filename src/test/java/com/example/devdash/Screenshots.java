package com.example.devdash;

import com.example.devdash.controller.DashboardController;
import com.example.devdash.controller.cards.github.GitHubSample;
import com.example.devdash.controller.cards.pomodoro.PomodoroCardController;
import com.example.devdash.helper.data.Session;
import com.example.devdash.helper.data.SqliteConnection;
import com.example.devdash.helper.data.TestDatabase;
import com.example.devdash.helper.ui.Theme;
import com.example.devdash.helper.ui.LiquidFill;
import com.example.devdash.model.auth.LoginModel;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/**
 * Draws the app with sample data into PNG files, without opening a window.
 * Run with: mvnw test -Dtest=Screenshots -Ddevdash.shots=folder
 */
@EnabledIfSystemProperty(named = "devdash.shots", matches = ".+")
class Screenshots {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Scene scene;

    @Test
    void draw(@TempDir Path folder) throws Exception {
        System.setProperty("devdash.db", folder.resolve("sample.db").toString());
        CompletableFuture<Void> done = new CompletableFuture<>();
        Platform.startup(() -> {
            try {
                drawAll();
                done.complete(null);
            } catch (Throwable e) {
                done.completeExceptionally(e);
            }
        });
        try {
            done.get();
        } finally {
            SqliteConnection.close();
            Platform.exit();
        }
    }

    private void drawAll() throws Exception {
        scene = Main.createScene(1200, 800);
        both("login");
        press("Log in");
        save("login-error");
        Main.setRoot("main/SignupPage");
        both("signup");

        Session.getInstance().setUser(LoginModel.getInstance().signup("sam", "Sam", "Lee", "sample password"));
        Main.setRoot("main/Dashboard");
        both("empty");
        press("Progress");
        save("progress-empty");
        press("Leaderboard");
        save("leaderboard-empty");

        addSampleData(SqliteConnection.getConnection());
        Main.setRoot("main/Dashboard");
        GitHubSample.fill(dashboard());
        runTimer(9 * 60);
        both("dashboard");
        press("Progress");
        both("progress");
        press("Leaderboard");
        both("leaderboard");

        press("Typing test");
        resize(964, 641); // the smallest window, less its frame
        save("small");
        resize(1904, 1001);
        save("large");
    }

    private void both(String name) throws Exception {
        Main.changeTheme(Theme.DARK);
        press("Switch to the dark theme"); // the dashboard also changes its icon
        save(name + "-dark");
        Main.changeTheme(Theme.LIGHT);
        press("Switch to the light theme");
        save(name + "-light");
    }

    private DashboardController dashboard() throws Exception {
        var field = Main.class.getDeclaredField("controller");
        field.setAccessible(true);
        return (DashboardController) field.get(null);
    }

    /** Moves the timer on without waiting. */
    private void runTimer(int seconds) throws Exception {
        var field = DashboardController.class.getDeclaredField("cards");
        field.setAccessible(true);
        for (Object card : (java.util.List<?>) field.get(dashboard())) {
            if (!(card instanceof PomodoroCardController)) continue;
            var tick = PomodoroCardController.class.getDeclaredMethod("tick");
            tick.setAccessible(true);
            for (int i = 0; i < seconds; i++) tick.invoke(card);
        }
        ((LiquidFill) scene.lookup("#liquid")).settle();
    }

    private void press(String text) {
        for (Node node : scene.getRoot().lookupAll("*")) {
            if (node instanceof ButtonBase button && (text.equals(button.getText()) || text.equals(button.getAccessibleText()))) button.fire();
        }
    }

    private void resize(double width, double height) throws Exception {
        var root = scene.getRoot();
        var sheets = scene.getStylesheets();
        scene.setRoot(new javafx.scene.layout.Pane());
        Scene resized = new Scene(root, width, height);
        resized.getStylesheets().setAll(sheets);
        scene = resized;
    }

    private void save(String name) throws Exception {
        WritableImage image = scene.snapshot(null); // the first pass lays out, the second draws the final layout
        image = scene.snapshot(null);
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        PixelReader pixels = image.getPixelReader();
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) output.setRGB(x, y, pixels.getArgb(x, y));
        }
        File folder = new File(System.getProperty("devdash.shots"));
        folder.mkdirs();
        ImageIO.write(output, "png", new File(folder, name + ".png"));
    }

    private static void addSampleData(Connection db) throws Exception {
        LocalDate today = LocalDate.now();
        TestDatabase.run(db, "INSERT INTO Sprint (userId, name, startDate, endDate) VALUES (1, 'Search page', '"
                + today.minusDays(4) + "', '" + today.plusDays(10) + "')");
        String[][] tasks = {
                {"Write the setup guide", "BACKLOG", "0", null}, {"Try a smaller base image", "BACKLOG", "0", null},
                {"Ask for feedback on the filters", "BACKLOG", "1", today.plusDays(12).toString()},
                {"Fix results jumping while images load", "TODO", "2", today.minusDays(1).toString()},
                {"Remember the last search", "TODO", "1", today.plusDays(3).toString()},
                {"Add an index for title search", "IN_PROGRESS", "1", today.plusDays(2).toString()},
                {"Show a message when nothing matches", "DONE", "1", null}, {"Move search into its own page", "DONE", "0", null}};
        for (String[] task : tasks) {
            TestDatabase.run(db, "INSERT INTO Task (userId, sprintId, description, status, priority, dueDate) VALUES (1, "
                    + (task[1].equals("BACKLOG") ? "NULL" : "1") + ", '" + task[0] + "', '" + task[1] + "', " + task[2]
                    + ", " + (task[3] == null ? "NULL" : "'" + task[3] + "'") + ")");
        }

        TestDatabase.run(db, "INSERT INTO PomodoroSession (userId, startTime, endTime, duration, completed) VALUES (1, '"
                + today + " 09:00:00', '" + today + " 10:20:00', 4500, 1)");

        Random random = new Random(3);
        for (int i = 0; i < 24; i++) {
            String time = LocalDateTime.now().minusDays(24 - i).format(TIME);
            double wpm = i == 9 ? 24 : 52 + i * 0.6 + random.nextGaussian() * 4;
            TestDatabase.run(db, "INSERT INTO TypingSession (userId, testLength, punctuation, startTime, endTime, wpm, accuracy) VALUES (1, 10, 0, '"
                    + time + "', '" + time + "', " + wpm + ", " + (90 + random.nextInt(2) * 10) + ")");
        }
        TestDatabase.run(db, "UPDATE User SET typingStreak = 6");
        TestDatabase.run(db, "INSERT INTO User (username, firstName, lastName, password) VALUES ('robin', 'Robin', 'Ash', 'x')");
        String monday = today.minusDays(2) + " 10:00:00";
        TestDatabase.run(db, "INSERT INTO TypingSession (userId, testLength, punctuation, startTime, endTime, wpm, accuracy) VALUES (2, 10, 0, '"
                + monday + "', '" + monday + "', 64, 90)");
    }
}
