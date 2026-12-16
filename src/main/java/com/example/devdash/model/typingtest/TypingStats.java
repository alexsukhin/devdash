package com.example.devdash.model.typingtest;

import java.util.ArrayList;
import java.util.List;

/**
 * Works out which results are outliers and the trend through the rest.
 * Outliers fall more than 1.5 interquartile ranges outside the middle half,
 * or below 10 words per minute.
 */
public class TypingStats {

    /** Straight line through the results, where x is the attempt number from 0. */
    public record Trend(int firstAttempt, int lastAttempt, double slope, double intercept) {
        public double at(int attempt) {
            return slope * attempt + intercept;
        }
    }

    private static final double MIN_WPM = 10;

    private final List<Double> wpm;
    private final double lowerBound;
    private final double upperBound;

    /**
     * @param wpm Words per minute of each attempt, oldest first
     */
    public TypingStats(List<Double> wpm) {
        this.wpm = List.copyOf(wpm);
        List<Double> sorted = this.wpm.stream().sorted().toList();
        double q1 = percentile(sorted, 25);
        double q3 = percentile(sorted, 75);
        double margin = 1.5 * (q3 - q1);
        lowerBound = Math.max(MIN_WPM, q1 - margin);
        upperBound = q3 + margin;
    }

    public boolean isOutlier(int attempt) {
        double value = wpm.get(attempt);
        return value < lowerBound || value > upperBound;
    }

    /**
     * Least-squares line through the attempts that are not outliers.
     *
     * @return The trend, or null with fewer than two usable attempts
     */
    public Trend trend() {
        List<Integer> valid = new ArrayList<>();
        for (int i = 0; i < wpm.size(); i++) if (!isOutlier(i)) valid.add(i);
        int n = valid.size();
        if (n < 2) return null;

        double sumX = 0, sumY = 0, sumXY = 0, sumXX = 0;
        for (int x : valid) {
            double y = wpm.get(x);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumXX += (double) x * x;
        }
        double slope = (n * sumXY - sumX * sumY) / (n * sumXX - sumX * sumX);
        return new Trend(valid.get(0), valid.get(n - 1), slope, (sumY - slope * sumX) / n);
    }

    static double percentile(List<Double> sorted, double percentile) {
        if (sorted.isEmpty()) return 0;
        double index = percentile / 100.0 * (sorted.size() - 1);
        int lower = (int) Math.floor(index);
        int upper = (int) Math.ceil(index);
        double weight = index - lower;
        return sorted.get(lower) * (1 - weight) + sorted.get(upper) * weight;
    }
}
