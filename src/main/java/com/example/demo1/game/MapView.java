package com.example.demo1.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.demo1.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MapView extends View {

    public interface OnLevelClickListener{
        void onLevelClick(int level);
    }

    private OnLevelClickListener  listener;

    public void setOnLevelClickListener(OnLevelClickListener l) {
        listener = l;
    }

    private static class lvlButton{
        int level;
        float x, y;
        int color = Color.RED;
        lvlButton(int level, float x, float y){
            this.level = level;
            this.x = x;
            this.y = y;
        }
    }

    private final List<lvlButton> btns = new ArrayList<>();
    private List<Integer> idxActive = new ArrayList<>();
    private static final float BUTTON_RADIUS = 200f;

    private Paint btnPaint;

    private float downX, downY;
    private int touchSlop;

    private Paint linePaint;
    private Paint bgPaint;
    private Bitmap background;
    private final Rect src = new Rect(); // cały obraz
    private final Rect dst = new Rect(); //widoczny obraz

    private float scale = 1f;
    private float camX = 0f;
    private float lastTouchX; //ostatnie X dodtknięcia palcem
    private void init() {
        bgPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        background = BitmapFactory.decodeResource(getResources(), R.drawable.bg_map1);

        btnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        btnPaint.setColor(Color.RED);

        linePaint = new Paint();
        linePaint.setColor(Color.BLACK);
        linePaint.setStrokeWidth(10f);

        touchSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();

        float y = background.getHeight();
        float x = background.getWidth();

        btns.add(new lvlButton(1, x*0.1f, y /2f + 200));
        btns.add(new lvlButton(2, x*0.25f, y /2f - 200));
        btns.add(new lvlButton(3, x*0.35f, y /2f));
        btns.add(new lvlButton(4, x*0.5f, y /2f + 500));
        btns.add(new lvlButton(5, x*0.5f, y /2f - 500));
        btns.add(new lvlButton(6, x*0.8f, y /2f));

        



    }



    public MapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        scale = (float) h / background.getHeight();
        dst.set(0, 0, w, h);
        clampCamera();

        //fix żeby swipe w lewo nie wychodził ci do title
        if (Build.VERSION.SDK_INT >= 29) {
            setSystemGestureExclusionRects(
                    Collections.singletonList(new Rect(0, 0, w, h)));
        }
    }

    private float visibleWidth() {
        return getWidth() / scale;
    }

    private void clampCamera() {
        float maxX = Math.max(0, background.getWidth() - visibleWidth());
        camX = Math.max(0, Math.min(camX, maxX));
    }


    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastTouchX = downX = e.getX();
                downY = e.getY();
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - lastTouchX;
                lastTouchX = e.getX();
                camX -= dx / scale;
                clampCamera();
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                if(Math.abs(e.getX() - downX) < touchSlop && Math.abs(e.getY() - downY) < touchSlop){
                    handleTap(e.getX(), e.getY());
                }
                return true;
        }
        return super.onTouchEvent(e);
    }

    private void handleTap(float screenX, float screenY){
        float worldX = camX + screenX / scale;
        float worldY = screenY / scale;
        for (lvlButton b : btns){
            float diffX = worldX - b.x;
            float diffY = worldY - b.y;
            b.color = Color.RED;
            if(diffX * diffX + diffY * diffY <= BUTTON_RADIUS * BUTTON_RADIUS){
                b.color = Color.WHITE;
                invalidate();
                if(listener != null){
                    listener.onLevelClick(b.level);
                }
                return;
            }
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        src.set((int) camX, 0, (int) (camX + visibleWidth()), background.getHeight());
        canvas.drawBitmap(background, src, dst, bgPaint);
        float lastScreenX = 0;
        float lastScreenY = getHeight()/2;
        for(lvlButton b : btns){
            float screenX = (b.x - camX) * scale;
            float screenY = b.y * scale;
            btnPaint.setColor(b.color);

            canvas.drawLine(lastScreenX, lastScreenY, screenX, screenY, linePaint);
            canvas.drawCircle(screenX, screenY, BUTTON_RADIUS * scale, btnPaint);

            lastScreenX = screenX;
            lastScreenY = screenY;

        }



    }

}