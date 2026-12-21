package com.example.colorstudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/**
 * 分组标题右侧的展开/收起三角：宽 9dp、宽高比 1.75:1（同 SmartisanMusic-Revived 的 CaretAspect）。
 * 默认尖朝下（展开态）。
 */
public class CaretView extends View {
    public static final float ASPECT = 1.75f;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean pointingDown = true;

    public CaretView(Context c, int color, boolean pointingDown) {
        super(c);
        this.pointingDown = pointingDown;
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
    }

    public void setPointingDown(boolean down) {
        if (this.pointingDown == down) return;
        this.pointingDown = down;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = Ui.dp(getContext(), 9f);
        int h = Math.max(1, Math.round(w / ASPECT));
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float pad = h * 0.12f;
        path.reset();
        if (pointingDown) {
            path.moveTo(pad, pad * 0.6f);
            path.lineTo(w - pad, pad * 0.6f);
            path.lineTo(w / 2f, h - pad);
        } else {
            path.moveTo(pad, h - pad * 0.6f);
            path.lineTo(w - pad, h - pad * 0.6f);
            path.lineTo(w / 2f, pad);
        }
        path.close();
        canvas.drawPath(path, paint);
    }
}
