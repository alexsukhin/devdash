package com.example.devdash.helper.ui;

import javafx.animation.AnimationTimer;
import javafx.scene.layout.Region;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;

/**
 * Liquid that fills its area up to a level. The surface moves while the timer runs,
 * and the level glides to a new value instead of jumping.
 */
public class LiquidFill extends Region {

    private static final double CORNER = 20; // twice the tile radius in style.css
    private static final double WAVE_HEIGHT = 4;
    private static final double WAVE_LENGTH = 150;
    private static final int STEP = 8;

    private final Path liquid = new Path();
    private double target;
    private double level;
    private double swell;  // 0 when still, 1 when running
    private double phase;
    private boolean running;
    private long lastFrame;

    private final AnimationTimer animation = new AnimationTimer() {
        @Override
        public void handle(long now) {
            if (now - lastFrame < 30_000_000) return; // about 30 frames a second is plenty
            lastFrame = now;
            phase += 0.07;
            level += (target - level) * 0.12;
            swell += ((running ? 1 : 0) - swell) * 0.08;
            if (!running && Math.abs(target - level) < 0.001 && swell < 0.01) {
                level = target;
                swell = 0;
                stop();
            }
            draw();
        }
    };

    public LiquidFill() {
        liquid.getStyleClass().add("liquid");
        liquid.setManaged(false);
        getChildren().add(liquid);
        setMouseTransparent(true);

        Rectangle corners = new Rectangle();
        corners.setArcWidth(CORNER);
        corners.setArcHeight(CORNER);
        corners.widthProperty().bind(widthProperty());
        corners.heightProperty().bind(heightProperty());
        setClip(corners);
    }

    /**
     * @param level 0 for empty, 1 for full
     */
    public void setLevel(double level) {
        target = level;
        animation.start();
    }

    public void setRunning(boolean running) {
        this.running = running;
        animation.start();
    }

    /**
     * Stops moving and shows the final level straight away.
     */
    public void settle() {
        animation.stop();
        level = target;
        draw();
    }

    @Override
    protected void layoutChildren() {
        draw();
    }

    private void draw() {
        double width = getWidth();
        double height = getHeight();
        double surface = height * (1 - level);
        double wave = level > 0.995 || level < 0.005 ? 0 : WAVE_HEIGHT * (0.5 + swell / 2);

        liquid.getElements().setAll(new MoveTo(0, height));
        for (double x = 0; x < width + STEP; x += STEP) {
            double angle = x / WAVE_LENGTH * 2 * Math.PI;
            liquid.getElements().add(new LineTo(x,
                    surface + wave * (Math.sin(angle + phase) + 0.4 * Math.sin(angle * 2.3 - phase * 1.4))));
        }
        liquid.getElements().addAll(new LineTo(width + STEP, height), new ClosePath());
    }
}
