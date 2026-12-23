package app.superflow;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.List;

final class Board extends View {
    private static final int[] COLORS = {
        0xff52efc3, 0xffff806a, 0xffffd461, 0xff6dacff, 0xffd591ff,
        0xffb7ef56, 0xffff75b7, 0xff66edff, 0xffffab52, 0xffb9bfef
    };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Game game;
    private final Runnable changed;
    private float unit, left, top, lastX, lastY;

    Board(Context context, Game game, Runnable changed) {
        super(context);
        this.game = game;
        this.changed = changed;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        setContentDescription("Drag between matching letters through their diamonds");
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
        float radius = unit * .47f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xff1c253c);
        for (int cell = 0; cell < puzzle.terminal.length; cell++) {
            canvas.drawRoundRect(x(cell) - radius, y(cell) - radius, x(cell) + radius,
                    y(cell) + radius, unit * .11f, unit * .11f, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < puzzle.pairs; i++) {
            List<Integer> path = game.paths.get(i);
            if (path.isEmpty()) continue;
            Path line = new Path();
            line.moveTo(x(path.get(0)), y(path.get(0)));
            for (int cell : path) line.lineTo(x(cell), y(cell));
            paint.setColor(COLORS[i]);
            paint.setAlpha(36);
            paint.setStrokeWidth(unit * .49f);
            canvas.drawPath(line, paint);
            paint.setAlpha(255);
            paint.setStrokeWidth(unit * .24f);
            canvas.drawPath(line, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        for (int cell = 0; cell < puzzle.terminal.length; cell++) {
            boolean diamond = puzzle.relay[cell] >= 0;
            int color = diamond ? puzzle.relay[cell] : puzzle.terminal[cell];
            if (color < 0) continue;
            float cx = x(cell), cy = y(cell);
            paint.setColor(COLORS[color]);
            if (diamond) {
                canvas.save();
                canvas.rotate(45, cx, cy);
                float r = unit * .2f;
                canvas.drawRect(cx - r, cy - r, cx + r, cy + r, paint);
                canvas.restore();
            } else {
                canvas.drawCircle(cx, cy, unit * .34f, paint);
            }
            paint.setColor(0xff101528);
            paint.setTextSize(unit * (diamond ? .25f : .35f));
            canvas.drawText(String.valueOf((char) ('A' + color)), cx,
                    cy - (paint.ascent() + paint.descent()) / 2, paint);
        }
    }

    private int cellAt(float px, float py) {
        int col = (int) Math.floor((px - left) / unit);
        int row = (int) Math.floor((py - top) / unit);
        int n = game.puzzle.size;
        if (row < 0 || col < 0 || row >= n || col >= n) return -1;
        return row * n + col;
    }

    private void trace(float px, float py) {
        float dx = px - lastX, dy = py - lastY;
        int steps = (int) (Math.max(Math.abs(dx), Math.abs(dy)) * 4 / unit) + 1;
        for (int i = 1; i <= steps; i++) {
            int cell = cellAt(lastX + dx * i / steps, lastY + dy * i / steps);
            if (cell >= 0) game.extend(cell);
        }
        lastX = px;
        lastY = py;
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            lastX = event.getX();
            lastY = event.getY();
            int cell = cellAt(lastX, lastY);
            if (cell < 0 || game.won()) return false;
            game.begin(cell);
        } else if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
            game.finish(true);
        } else if (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) {
            for (int i = 0; i < event.getHistorySize(); i++) {
                trace(event.getHistoricalX(i), event.getHistoricalY(i));
            }
            trace(event.getX(), event.getY());
            if (action == MotionEvent.ACTION_UP) {
                game.finish(false);
                changed.run();
            }
        }
        invalidate();
        return true;
    }
}
