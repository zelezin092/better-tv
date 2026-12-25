package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;

/**
 * Local change: the board of the snake. Android paints a whole view again however little of it changed, so the board is made
 * of small ones, and a step only asks for those with a cell that changed. Every piece is a picture painted once.
 */
final class SnakeView extends ViewGroup {
    private static final int PATCH = 4, HEAD = 16, FOOD = 20, PIECES = 21;
    private static final int BODY = 0xFF2EE6A6, SHINE = 0xFFC8FFE9, BAIT = 0xFFFFB454;

    private final Snake snake;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int across, down;
    private final Rect[] from = new Rect[PIECES];
    private Bitmap pieces;
    private int cell;

    SnakeView(Context context, Snake snake) {
        super(context);
        this.snake = snake;
        across = (snake.cols + PATCH - 1) / PATCH;
        down = (snake.rows + PATCH - 1) / PATCH;
        setLayoutDirection(LAYOUT_DIRECTION_LTR);   // right is right in every language
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        setWillNotDraw(false);
        for (int i = 0; i < across * down; i++) addView(new Patch(context, i % across * PATCH, i / across * PATCH));
    }

    /** After a step. */
    void moved() { for (int i = 0; i < snake.changes; i++) touch(snake.changed[i]); }

    /** After a new game. */
    void all() { for (int i = 0; i < getChildCount(); i++) getChildAt(i).invalidate(); }

    private void touch(int c) { getChildAt(c / snake.cols / PATCH * across + c % snake.cols / PATCH).invalidate(); }

    @Override
    protected void onMeasure(int w, int h) {
        int size = Math.max(1, Math.min(MeasureSpec.getSize(w) / snake.cols, MeasureSpec.getSize(h) / snake.rows));
        if (size != cell) {
            cell = size;
            paintPieces();
        }
        int patch = MeasureSpec.makeMeasureSpec(cell * PATCH, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(patch, patch);
        setMeasuredDimension(cell * snake.cols, cell * snake.rows);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int s = cell * PATCH;
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).layout(i % across * s, i / across * s, (i % across + 1) * s, (i / across + 1) * s);
    }

    /** What never changes: the ground and its dots. */
    @Override
    protected void onDraw(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0F1622);
        canvas.drawRoundRect(0, 0, getWidth(), getHeight(), cell * .4f, cell * .4f, paint);
        paint.setColor(0x14F6F1EA);
        for (int y = 1; y < snake.rows; y++) for (int x = 1; x < snake.cols; x++) canvas.drawCircle(x * cell, y * cell, cell * .035f, paint);
    }

    private final class Patch extends View {
        private final int left, top;
        private final Rect to = new Rect();

        Patch(Context context, int left, int top) {
            super(context);
            this.left = left;
            this.top = top;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            for (int y = top; y < Math.min(top + PATCH, snake.rows); y++) for (int x = left; x < Math.min(left + PATCH, snake.cols); x++) {
                int c = y * snake.cols + x, piece = c == snake.food() ? FOOD : c == snake.head() ? HEAD + snake.heading() : snake.sides[c];
                if (piece == 0) continue;
                to.set((x - left) * cell, (y - top) * cell, (x - left + 1) * cell, (y - top + 1) * cell);
                canvas.drawBitmap(pieces, from[piece], to, null);
            }
        }
    }

    // --- The pieces, once for each size: under 300 KB on a 1080p screen ------------------------------------------

    private void paintPieces() {
        pieces = Bitmap.createBitmap(cell * PIECES, cell, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(pieces);
        for (int i = 0; i < PIECES; i++) {
            from[i] = new Rect(i * cell, 0, (i + 1) * cell, cell);
            canvas.save();
            canvas.clipRect(from[i]);
            canvas.translate((i + .5f) * cell, cell / 2f);
            if (i == FOOD) food(canvas);
            else if (i >= HEAD) head(canvas, i - HEAD);
            else if (i > 0) body(canvas, i);
            canvas.restore();
        }
    }

    /** A tube of light, through the middle of the cell, to each side in the bits. */
    private void body(Canvas canvas, int bits) {
        Path path = new Path();
        boolean begun = false;
        for (int way = 0; way < 4; way++) {
            if ((bits & 1 << way) == 0) continue;
            float x = way == Snake.RIGHT ? cell : way == Snake.LEFT ? -cell : 0, y = way == Snake.DOWN ? cell : way == Snake.UP ? -cell : 0;
            if (begun) path.lineTo(x, y);
            else {
                path.moveTo(x, y);
                path.lineTo(0, 0);
            }
            begun = true;
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        stroke(canvas, path, .98f, BODY & 0xFFFFFF | 0x1C000000);
        stroke(canvas, path, .82f, BODY & 0xFFFFFF | 0x2E000000);
        stroke(canvas, path, .66f, BODY & 0xFFFFFF | 0x50000000);
        stroke(canvas, path, .5f, BODY);
        stroke(canvas, path, .16f, SHINE);
        paint.setStyle(Paint.Style.FILL);
    }

    private void stroke(Canvas canvas, Path path, float wide, int colour) {
        paint.setStrokeWidth(wide * cell);
        paint.setColor(colour);
        canvas.drawPath(path, paint);
    }

    private void head(Canvas canvas, int way) {
        body(canvas, 1 << (way + 2) % 4);
        canvas.rotate(90 * (way - Snake.RIGHT));
        paint.setColor(BODY);
        canvas.drawCircle(cell * .04f, 0, cell * .36f, paint);
        for (int side = -1; side <= 1; side += 2) {
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(cell * .14f, side * cell * .17f, cell * .11f, paint);
            paint.setColor(0xFF0B0E14);
            canvas.drawCircle(cell * .18f, side * cell * .17f, cell * .06f, paint);
        }
    }

    private void food(Canvas canvas) {
        paint.setShader(new RadialGradient(0, 0, cell / 2f, BAIT & 0xFFFFFF | 0x90000000, BAIT & 0xFFFFFF, Shader.TileMode.CLAMP));
        canvas.drawCircle(0, 0, cell / 2f, paint);
        paint.setShader(null);
        paint.setColor(BAIT);
        canvas.drawCircle(0, 0, cell * .24f, paint);
        paint.setColor(0xFFFFF1DC);
        canvas.drawCircle(-cell * .07f, -cell * .07f, cell * .08f, paint);
    }
}
