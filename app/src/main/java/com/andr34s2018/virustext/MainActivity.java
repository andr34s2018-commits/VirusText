package com.andr34s2018.virustext;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private GameView game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createTextFileOnce();
        game = new GameView();
        setContentView(game);
    }

    private void createTextFileOnce() {
        try {
            File base = getExternalFilesDir(null);
            if (base == null) base = getFilesDir();
            File folder = new File(base, "Virus");
            if (!folder.exists() && !folder.mkdirs()) throw new Exception("Cannot create Virus folder");
            File output = new File(folder, "virus.txt");
            if (!output.exists()) {
                try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                        new FileOutputStream(output), StandardCharsets.UTF_8))) {
                    for (int i = 1; i <= 1000; i++) {
                        writer.write("VirusText sample line " + i + " - Welcome to VirusText!");
                        writer.newLine();
                    }
                }
            }
            Toast.makeText(this, "Text file ready: Virus/virus.txt (1,000 lines)", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "File creation failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onPause() {
        if (game != null) game.pauseGame();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (game != null) game.resumeGame();
    }

    private class GameView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float density;
        private float groundY, playerY, velocity;
        private float obstacleX;
        private long lastFrame;
        private int score = 0;
        private boolean started = false, gameOver = false, paused = false;
        private final float gravity = 2200f;
        private final float jumpPower = -790f;

        GameView() {
            super(MainActivity.this);
            density = getResources().getDisplayMetrics().density;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            reset();
        }

        private float dp(float v) { return v * density; }

        private void reset() {
            groundY = getHeight() > 0 ? getHeight() - dp(92) : dp(600);
            playerY = groundY - dp(38);
            velocity = 0;
            obstacleX = getWidth() > 0 ? getWidth() + dp(100) : dp(500);
            score = 0;
            started = false;
            gameOver = false;
            lastFrame = 0;
        }

        void pauseGame() { paused = true; }
        void resumeGame() { paused = false; lastFrame = 0; invalidate(); }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            groundY = h - dp(92);
            if (!started) playerY = groundY - dp(38);
            if (obstacleX < 0 || obstacleX > w + dp(300)) obstacleX = w + dp(100);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            groundY = h - dp(92);
            c.drawColor(0xFF101827);

            p.setColor(0xFF18263B);
            c.drawCircle(w * .82f, h * .16f, dp(65), p);
            p.setColor(0xFF243B55);
            for (int i = 0; i < 6; i++) c.drawRect(i * w / 6f, groundY + dp(18), (i + 1) * w / 6f, h, p);

            p.setColor(0xFF5CE1E6);
            c.drawRect(0, groundY, w, groundY + dp(5), p);

            if (started && !gameOver && !paused) updateGame(w);
            drawPlayer(c);
            drawObstacle(c);

            p.setColor(0xFFFFFFFF);
            p.setTextSize(dp(26));
            p.setFakeBoldText(true);
            c.drawText("VGAME", dp(22), dp(48), p);
            p.setTextSize(dp(18));
            p.setFakeBoldText(false);
            c.drawText("SCORE  " + score, dp(22), dp(78), p);

            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(dp(17));
            if (!started) {
                c.drawText("TAP TO START  •  TAP TO JUMP", w / 2f, h * .62f, p);
            } else if (gameOver) {
                p.setTextSize(dp(27));
                p.setFakeBoldText(true);
                c.drawText("GAME OVER", w / 2f, h * .43f, p);
                p.setTextSize(dp(16));
                p.setFakeBoldText(false);
                c.drawText("Tap to restart", w / 2f, h * .43f + dp(34), p);
            }
            p.setTextAlign(Paint.Align.LEFT);
            if (!paused) postInvalidateDelayed(16);
        }

        private void updateGame(float width) {
            long now = System.nanoTime();
            float dt = lastFrame == 0 ? 0.016f : Math.min((now - lastFrame) / 1_000_000_000f, 0.04f);
            lastFrame = now;
            velocity += gravity * dt;
            playerY += velocity * dt;
            float floor = groundY - dp(38);
            if (playerY >= floor) { playerY = floor; velocity = 0; }
            obstacleX -= dp(260) * dt;
            if (obstacleX < -dp(35)) {
                obstacleX = width + dp(40);
                score++;
            }
            RectF player = new RectF(dp(58), playerY, dp(96), playerY + dp(38));
            RectF obstacle = new RectF(obstacleX, groundY - dp(42), obstacleX + dp(30), groundY);
            if (RectF.intersects(player, obstacle)) gameOver = true;
        }

        private void drawPlayer(Canvas c) {
            p.setColor(0xFFFFD166);
            c.drawRoundRect(new RectF(dp(58), playerY, dp(96), playerY + dp(38)), dp(5), dp(5), p);
            p.setColor(0xFF172033);
            c.drawRect(dp(82), playerY + dp(9), dp(88), playerY + dp(15), p);
        }

        private void drawObstacle(Canvas c) {
            p.setColor(0xFFFF5D73);
            c.drawRoundRect(new RectF(obstacleX, groundY - dp(42), obstacleX + dp(30), groundY), dp(4), dp(4), p);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                if (!started || gameOver) {
                    reset();
                    started = true;
                } else if (playerY >= groundY - dp(38) - dp(1)) {
                    velocity = jumpPower * density;
                }
                invalidate();
                return true;
            }
            return true;
        }
    }
}
