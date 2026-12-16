package com.example.devdash.controller.cards.typingtest;

import com.example.devdash.helper.data.Session;
import com.example.devdash.model.typingtest.TypingSession;
import com.example.devdash.model.typingtest.TypingStats;
import com.example.devdash.model.typingtest.TypingTestModel;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;

import java.util.Comparator;
import java.util.List;

/**
 * Controller for the progress pane: every test as a dot, with a trend line
 * that ignores unusually fast or slow results.
 *
 * Author: Alexander Sukhin
 * Version: 20/08/2025
 */
public class StatsController implements TypingTestPaneController {

    @FXML private Label summary;
    @FXML private LineChart<Number, Number> chart;
    @FXML private NumberAxis attemptAxis;

    private final TypingTestModel typingModel = new TypingTestModel();
    private final int userId = Session.getInstance().getUserId();

    @Override
    public void resetPane() {
        chart.getData().clear();
        List<TypingSession> sessions = typingModel.getSessions(userId);
        sessions.sort(Comparator.comparing(TypingSession::getStartTime));
        chart.setVisible(!sessions.isEmpty());
        chart.setManaged(!sessions.isEmpty());
        summary.getStyleClass().remove("dim");
        if (sessions.isEmpty()) {
            summary.getStyleClass().add("dim");
            summary.setText("Finish a typing test and your speed will show up here.");
            return;
        }

        List<Double> wpm = sessions.stream().map(TypingSession::getWpm).toList();
        summary.setText(String.format("%d %s, averaging %.0f WPM. Best %.0f.", wpm.size(), wpm.size() == 1 ? "test" : "tests",
                wpm.stream().mapToDouble(d -> d).average().orElse(0), wpm.stream().mapToDouble(d -> d).max().orElse(0)));
        attemptAxis.setLowerBound(0);
        int tick = 1 + (wpm.size() - 1) / 8;
        attemptAxis.setUpperBound((wpm.size() / tick + 1) * tick);
        attemptAxis.setTickUnit(tick);

        TypingStats stats = new TypingStats(wpm);
        XYChart.Series<Number, Number> trendLine = new XYChart.Series<>();
        TypingStats.Trend trend = stats.trend();
        if (trend != null) {
            for (int attempt : new int[]{trend.firstAttempt(), trend.lastAttempt()}) {
                trendLine.getData().add(new XYChart.Data<>(attempt + 1, trend.at(attempt)));
            }
        }

        XYChart.Series<Number, Number> results = new XYChart.Series<>();
        for (int i = 0; i < wpm.size(); i++) results.getData().add(new XYChart.Data<>(i + 1, wpm.get(i)));
        chart.getData().add(trendLine);
        chart.getData().add(results);

        // The chart creates the dots when the data is added, so they can only be styled now
        trendLine.getData().forEach(end -> end.getNode().setVisible(false));
        for (int i = 0; i < wpm.size(); i++) {
            Node dot = results.getData().get(i).getNode();
            dot.getStyleClass().add(stats.isOutlier(i) ? "outlier" : "result");
            Tooltip.install(dot, new Tooltip(String.format("%.0f WPM on %s", wpm.get(i), sessions.get(i).getDay())));
        }
    }
}
