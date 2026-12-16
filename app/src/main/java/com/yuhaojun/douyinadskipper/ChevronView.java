package com.yuhaojun.douyinadskipper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/** 自绘的展开/收起箭头：黑色 V 形描边，切换时旋转 180°。 */
public class ChevronView extends View {
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path chevron = new Path();
    private boolean expanded = false;

    public ChevronView(Context context) {
        super(context);
        init();
    }

    public ChevronView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.rgb(30, 30, 30));
        strokePaint.setStrokeWidth(UiKit.dp(getContext(), 2));
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(getWidth(), getHeight()) / 2f;

        float halfWidth = radius * 0.34f;
        float depth = radius * 0.2f;
        chevron.reset();
        chevron.moveTo(cx - halfWidth, cy - depth);
        chevron.lineTo(cx, cy + depth);
        chevron.lineTo(cx + halfWidth, cy - depth);
        canvas.drawPath(chevron, strokePaint);
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        if (this.expanded == expanded) {
            return;
        }
        this.expanded = expanded;
        setRotation(expanded ? 180f : 0f);
    }
}
