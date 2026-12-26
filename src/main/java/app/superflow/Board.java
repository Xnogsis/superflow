package app.superflow;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.List;
import java.util.ArrayList;

final class Board extends View {
    private static final int[] COLORS = {
        0xff0dc99a, 0xffff646e, 0xffffca45, 0xff636bff, 0xffb280ff,
        0xffb2ef43, 0xfff36cca, 0xff51d9ff, 0xffff903b, 0xffeaeef6
    };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Game game;
    private final Runnable changed;
    private final Path line = new Path();
    private final Path activeInkPath = new Path();
    private final PathMeasure activeInkMeasure = new PathMeasure();
    private final DragInk ink = new DragInk();
    private final List<Integer> previousRoute = new ArrayList<>();
    private final float[] inkPoint = new float[2];
    private double lastInkX,lastInkY,lastTouchX,lastTouchY;
    private boolean inkPointValid;
    private int focus = -1;
    private int[] preview;
    private final boolean markers;
    private final boolean glow;
    private final DragHaptics haptics;
    private float pulse;
    private android.animation.ValueAnimator animation;
    private float unit, left, top, lastX, lastY;
    private float roundedUnit=-1;
    private PathEffect roundedCorners;
    private int dragPointer=-1;

    Board(Context context, Game game, boolean markers, Runnable changed) {
        super(context);
        this.game = game;
        this.changed = changed;
        this.markers = markers;
        glow = context.getSharedPreferences("superflow", Context.MODE_PRIVATE).getBoolean("glow", true);
        haptics = new DragHaptics(context.getSharedPreferences("superflow", Context.MODE_PRIVATE)
                .getInt("haptics", 0));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        setContentDescription("Connect matching colors and fill the grid");
    }

    private float x(int cell) {
        return left + unit * (cell % game.puzzle.size + .5f);
    }

    private float y(int cell) {
        return top + unit * (cell / game.puzzle.size + .5f);
    }

    @Override protected void onDraw(Canvas canvas) {
        Puzzle puzzle = game.puzzle;
        unit = Math.min(getWidth(), getHeight()) / (float) puzzle.size;
        left = (getWidth() - unit * puzzle.size) / 2;
        top = (getHeight() - unit * puzzle.size) / 2;
        float radius = unit * .483f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xff222831);
        for (int cell = 0; cell < puzzle.terminal.length; cell++) {
            float cx = x(cell), cy = y(cell);
            canvas.drawRoundRect(cx - radius, cy - radius, cx + radius,
                    cy + radius, unit * .08f, unit * .08f, paint);
        }
        // The active touch indicator follows the finger continuously, independently
        // of the optional pipe glow. Keep it safely within the board.
        if (game.dragColor() >= 0 && unit > 0) {
            float touchRadius = unit * .36f;
            float touchX = Math.max(left + touchRadius, Math.min(left + unit*puzzle.size - touchRadius, lastX));
            float touchY = Math.max(top + touchRadius, Math.min(top + unit*puzzle.size - touchRadius, lastY));
            paint.setColor(COLORS[game.dragColor()]);
            paint.setAlpha(48);
            canvas.drawCircle(touchX, touchY, touchRadius, paint);
            paint.setAlpha(255);
        }
        paint.setStyle(Paint.Style.STROKE);
        if (unit > 0 && roundedUnit != unit) {
            roundedUnit = unit;
            roundedCorners = new CornerPathEffect(unit * .14f);
        }
        paint.setPathEffect(roundedCorners);
        DragVisual drag = unit > 0 ? DragVisual.at(game, (lastX - left) / unit, (lastY - top) / unit) : null;
        for (int i = 0; i < puzzle.pairs; i++) {
            List<Integer> path = game.paths.get(i);
            if (path.isEmpty()) continue;
            line.rewind();
            line.moveTo(x(path.get(0)), y(path.get(0)));
            boolean live = drag != null && drag.color == i;
            int end = path.size() - (live && drag.shortenHead ? 1 : 0);
            for (int j = 1; j < end; j++) line.lineTo(x(path.get(j)), y(path.get(j)));
            if (live) line.lineTo(left + unit * drag.x, top + unit * drag.y);
            Path stroke = i == game.dragColor() && unit > 0 ? smoothActiveInk(path) : line;
            paint.setColor(COLORS[i]);
            if (glow) {
                paint.setAlpha(24);
                paint.setStrokeWidth(unit * .54f);
                canvas.drawPath(stroke, paint);
            }
            paint.setAlpha(255);
            paint.setStrokeWidth(unit * .24f);
            canvas.drawPath(stroke, paint);
        }
        paint.setPathEffect(null);
        if (preview != null) {
            paint.setColor(COLORS[focus]);
            paint.setStrokeWidth(unit * .12f);
            float startX = x(preview[0]), startY = y(preview[0]);
            float dx = x(preview[1]) - startX, dy = y(preview[1]) - startY;
            for (int i = 2; i <= 5; i++) {
                canvas.drawPoint(startX + dx * i / 6, startY + dy * i / 6, paint);
            }
            canvas.drawCircle(x(preview[1]), y(preview[1]), unit * .19f, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        boolean won = game.won();
        for (int cell = 0; cell < puzzle.terminal.length; cell++) {
            int color = puzzle.terminal[cell];
            if (color < 0) continue;
            float scale = color == focus || won ? pulse : 0;
            paint.setColor(COLORS[color]);
            canvas.drawCircle(x(cell), y(cell), unit * (.32f + .065f * scale), paint);
            if (markers) mark(canvas, cell, color);
        }
    }

    private void resetInk() {
        ink.reset();
        previousRoute.clear();
        inkPointValid=false;
    }

    private Path smoothActiveInk(List<Integer> path) {
        activeInkMeasure.setPath(line,false);
        double desired=activeInkMeasure.getLength()/unit;
        boolean prefix=previousRoute.size()<=path.size();
        if(prefix)for(int i=0;i<previousRoute.size();i++)
            if(!previousRoute.get(i).equals(path.get(i))){prefix=false;break;}
        double tx=DragTracker.project((lastX-left)/unit,game.puzzle.size);
        double ty=DragTracker.project((lastY-top)/unit,game.puzzle.size);
        double fingerMotion=inkPointValid?Math.hypot(tx-lastTouchX,ty-lastTouchY):0;
        // Only interpolate along a prefix of the *new valid path*. Backtracks
        // and changed bends never leave an old or illegal segment on screen.
        boolean sharedTip=inkPointValid && prefix && ink.length()<=desired
                && activeInkMeasure.getPosTan((float)(ink.length()*unit),inkPoint,null)
                && Math.hypot((inkPoint[0]-left)/unit-lastInkX,
                        (inkPoint[1]-top)/unit-lastInkY)<.12;
        boolean multiCell=path.size()-previousRoute.size()>1;
        double shown=ink.update(desired,prefix,sharedTip,multiCell,fingerMotion,android.os.SystemClock.uptimeMillis());
        previousRoute.clear();previousRoute.addAll(path);
        if(activeInkMeasure.getPosTan((float)(shown*unit),inkPoint,null)) {
            lastInkX=(inkPoint[0]-left)/unit;
            lastInkY=(inkPoint[1]-top)/unit;
            inkPointValid=true;
        } else {
            lastInkX=path.get(0)%game.puzzle.size+.5;
            lastInkY=path.get(0)/game.puzzle.size+.5;
            inkPointValid=true;
        }
        lastTouchX=tx;lastTouchY=ty;
        if(!ink.animating())return line;
        postInvalidateOnAnimation();
        activeInkPath.rewind();
        activeInkMeasure.getSegment(0,(float)(shown*unit),activeInkPath,true);
        return activeInkPath;
    }

    private void mark(Canvas canvas, int cell, int color) {
        float cx = x(cell), cy = y(cell), r = unit * .12f;
        paint.setColor(0xff141820);
        paint.setStrokeWidth(unit * .045f);
        switch (color) {
            case 0: canvas.drawCircle(cx, cy, r, paint); break;
            case 1: canvas.drawRect(cx - r, cy - r, cx + r, cy + r, paint); break;
            case 2:
                line.rewind();
                line.moveTo(cx, cy - r);
                line.lineTo(cx + r, cy + r);
                line.lineTo(cx - r, cy + r);
                line.close();
                canvas.drawPath(line, paint);
                break;
            case 3: canvas.drawLine(cx - r, cy, cx + r, cy, paint); break;
            case 4: canvas.drawLine(cx, cy - r, cx, cy + r, paint); break;
            case 5: canvas.drawLine(cx - r, cy + r, cx + r, cy - r, paint); break;
            case 6:
                canvas.drawLine(cx - r, cy - r, cx + r, cy + r, paint);
                canvas.drawLine(cx - r, cy + r, cx + r, cy - r, paint);
                break;
            case 7:
                canvas.drawCircle(cx - r * .7f, cy, r * .44f, paint);
                canvas.drawCircle(cx + r * .7f, cy, r * .44f, paint);
                break;
            case 8:
                canvas.drawLine(cx - r, cy - r * .5f, cx + r, cy - r * .5f, paint);
                canvas.drawLine(cx - r, cy + r * .5f, cx + r, cy + r * .5f, paint);
                break;
            case 9:
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawCircle(cx, cy, r, paint);
                paint.setStyle(Paint.Style.FILL);
                break;
        }
    }

    void nudge(int color) {
        preview = game.nudge(color);
        pulse(color);
    }

    void clearPreview() {
        preview = null;
        invalidate();
    }

    void pulse(int color) {
        if (animation != null) animation.cancel();
        focus = color;
        animation = android.animation.ValueAnimator.ofFloat(0, 1, 0);
        animation.setDuration(game.won() ? 380 : 190);
        animation.addUpdateListener(frame -> {
            pulse = (float) frame.getAnimatedValue();
            invalidate();
        });
        animation.start();
    }

    private int cellAt(float px, float py) {
        int col = (int) Math.floor((px - left) / unit);
        int row = (int) Math.floor((py - top) / unit);
        int n = game.puzzle.size;
        if (row < 0 || col < 0 || row >= n || col >= n) return -1;
        return row * n + col;
    }

    private void trace(float px, float py,long eventTime) {
        if (unit > 0) DragTracker.traceTimed(game, (lastX - left) / unit, (lastY - top) / unit,
                (px - left) / unit, (py - top) / unit,eventTime);
        lastX = px;
        lastY = py;
    }

    private void feedback(int event) {
        if (event == DragHaptics.NONE) return;
        int effect;
        if (event == DragHaptics.STEP) {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                effect = haptics.strength == 3 ? HapticFeedbackConstants.SEGMENT_TICK
                        : HapticFeedbackConstants.SEGMENT_FREQUENT_TICK;
            } else effect = haptics.strength == 3 ? HapticFeedbackConstants.VIRTUAL_KEY
                    : HapticFeedbackConstants.CLOCK_TICK;
        } else if (haptics.strength == 1) effect = HapticFeedbackConstants.CLOCK_TICK;
        else if (haptics.strength == 2) effect = HapticFeedbackConstants.VIRTUAL_KEY;
        else effect = android.os.Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.CONFIRM
                : HapticFeedbackConstants.LONG_PRESS;
        // Respect the View and Android system haptic settings; no override flags.
        performHapticFeedback(effect);
    }

    @Override public boolean performClick() {
        return super.performClick();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            lastX = event.getX();
            lastY = event.getY();
            int cell = cellAt(lastX, lastY);
            if (cell < 0 || game.won()) return false;
            clearPreview();
            game.begin(cell);
            game.gesture.beginTimed(event.getEventTime());
            resetInk();
            dragPointer = game.dragColor() >= 0 ? event.getPointerId(0) : -1;
            pulse(game.puzzle.terminal[cell]);
        } else if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
            game.finish(true);
            resetInk();
            dragPointer = -1;
        } else if (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) {
            if (dragPointer < 0) return true;
            int index = event.findPointerIndex(dragPointer);
            if (index < 0) {
                game.finish(true);
                resetInk();
                dragPointer = -1;
                postInvalidateOnAnimation();
                return true;
            }
            DragHaptics.State before = DragHaptics.capture(game);
            for (int i = 0; i < event.getHistorySize(); i++) {
                trace(event.getHistoricalX(index,i), event.getHistoricalY(index,i),event.getHistoricalEventTime(i));
            }
            trace(event.getX(index), event.getY(index),event.getEventTime());
            if (action == MotionEvent.ACTION_UP) game.completeAdjacentEndpoint();
            feedback(haptics.transition(before, DragHaptics.capture(game), event.getEventTime()));
            if (action == MotionEvent.ACTION_UP) {
                game.finish(false);
                resetInk();
                dragPointer = -1;
                performClick();
                changed.run();
                if (game.won() || (focus >= 0 && game.connected(focus))) pulse(focus);
            }
        }
        postInvalidateOnAnimation();
        return true;
    }
}
