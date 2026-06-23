package com.nacrrosmu.benbird;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import java.util.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(new GameView(this));
    }

    static final class GameView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random random = new Random();
        private final ArrayList<Pipe> pipes = new ArrayList<>();
        private float birdX, birdY, velocity, gravity, flap, pipeSpeed, pipeWidth, gap;
        private int score, best;
        private boolean running = false;
        private long lastFrame;

        GameView(android.content.Context context) { super(context); setFocusable(true); }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) { reset(false); }

        private void reset(boolean start) {
            int w = Math.max(getWidth(), 1), h = Math.max(getHeight(), 1);
            birdX = w * 0.28f; birdY = h * 0.45f; velocity = 0;
            gravity = h * 0.00105f; flap = -h * 0.025f; pipeSpeed = w * 0.006f;
            pipeWidth = w * 0.18f; gap = h * 0.25f; score = 0; pipes.clear();
            for (int i = 0; i < 4; i++) addPipe(w + i * w * 0.45f);
            running = start; lastFrame = System.nanoTime(); invalidate();
        }

        private void addPipe(float x) {
            float h = Math.max(getHeight(), 1);
            float min = h * 0.18f, max = h * 0.72f - gap;
            pipes.add(new Pipe(x, min + random.nextFloat() * Math.max(1, max - min)));
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            update();
            drawSky(canvas, w, h); drawPipes(canvas, h); drawBird(canvas); drawHud(canvas, w, h);
            postInvalidateOnAnimation();
        }

        private void update() {
            if (!running) return;
            float dt = Math.min(2.2f, (System.nanoTime() - lastFrame) / 16_666_667f);
            lastFrame = System.nanoTime(); velocity += gravity * dt; birdY += velocity * dt;
            Pipe last = pipes.get(pipes.size() - 1);
            for (Pipe p : pipes) {
                p.x -= pipeSpeed * dt;
                if (!p.scored && p.x + pipeWidth < birdX) { p.scored = true; score++; best = Math.max(best, score); }
            }
            if (pipes.get(0).x + pipeWidth < 0) { pipes.remove(0); addPipe(last.x + getWidth() * 0.45f); }
            if (birdY < 0 || birdY > getHeight() * 0.86f || hitPipe()) running = false;
        }

        private boolean hitPipe() {
            float r = getWidth() * 0.045f;
            RectF bird = new RectF(birdX - r, birdY - r, birdX + r, birdY + r);
            for (Pipe p : pipes) {
                RectF top = new RectF(p.x, 0, p.x + pipeWidth, p.gapTop);
                RectF bottom = new RectF(p.x, p.gapTop + gap, p.x + pipeWidth, getHeight() * 0.86f);
                if (RectF.intersects(bird, top) || RectF.intersects(bird, bottom)) return true;
            }
            return false;
        }

        private void drawSky(Canvas c, int w, int h) {
            paint.setShader(new LinearGradient(0, 0, 0, h, 0xFF75D7FF, 0xFFE8F9FF, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, paint); paint.setShader(null);
            paint.setColor(0xFFFFFFFF); c.drawCircle(w * .18f, h * .13f, w * .09f, paint); c.drawCircle(w * .26f, h * .12f, w * .06f, paint);
            paint.setColor(0xFF8BC34A); c.drawRect(0, h * .86f, w, h, paint);
            paint.setColor(0xFF6D4C41); c.drawRect(0, h * .91f, w, h, paint);
        }

        private void drawPipes(Canvas c, int h) {
            for (Pipe p : pipes) {
                paint.setColor(0xFF2EAD4B); c.drawRoundRect(p.x, 0, p.x + pipeWidth, p.gapTop, 16, 16, paint);
                c.drawRoundRect(p.x, p.gapTop + gap, p.x + pipeWidth, h * .86f, 16, 16, paint);
                paint.setColor(0xFF1B7E34); c.drawRect(p.x, p.gapTop - 22, p.x + pipeWidth, p.gapTop, paint);
                c.drawRect(p.x, p.gapTop + gap, p.x + pipeWidth, p.gapTop + gap + 22, paint);
            }
        }

        private void drawBird(Canvas c) {
            float r = getWidth() * 0.045f;
            paint.setColor(0xFFFFC107); c.drawCircle(birdX, birdY, r, paint);
            paint.setColor(0xFFFFF176); c.drawOval(birdX - r * 1.1f, birdY, birdX, birdY + r * .8f, paint);
            paint.setColor(0xFFFFFFFF); c.drawCircle(birdX + r * .35f, birdY - r * .25f, r * .23f, paint);
            paint.setColor(0xFF222222); c.drawCircle(birdX + r * .43f, birdY - r * .25f, r * .1f, paint);
            paint.setColor(0xFFFF7043); Path beak = new Path(); beak.moveTo(birdX + r, birdY); beak.lineTo(birdX + r * 1.55f, birdY + r * .25f); beak.lineTo(birdX + r, birdY + r * .45f); c.drawPath(beak, paint);
        }

        private void drawHud(Canvas c, int w, int h) {
            paint.setTextAlign(Paint.Align.CENTER); paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            paint.setColor(0xAA000000); paint.setTextSize(w * .08f); c.drawText(String.valueOf(score), w / 2f + 3, h * .1f + 3, paint);
            paint.setColor(Color.WHITE); c.drawText(String.valueOf(score), w / 2f, h * .1f, paint);
            if (!running) {
                paint.setColor(0x99000000); c.drawRoundRect(w * .08f, h * .33f, w * .92f, h * .58f, 28, 28, paint);
                paint.setColor(Color.WHITE); paint.setTextSize(w * .085f); c.drawText("笨鸟先飞", w / 2f, h * .405f, paint);
                paint.setTextSize(w * .044f); c.drawText("点击屏幕振翅，躲开水管", w / 2f, h * .47f, paint);
                c.drawText("最高分：" + best + "   点击开始", w / 2f, h * .525f, paint);
            }
        }

        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                if (!running) reset(true); velocity = flap; invalidate(); return true;
            }
            return true;
        }

        static final class Pipe { float x, gapTop; boolean scored; Pipe(float x, float gapTop) { this.x = x; this.gapTop = gapTop; } }
    }
}
