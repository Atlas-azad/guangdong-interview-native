package com.guangdong.interview;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

/**
 * 简易自动换行布局，用于标签、筛选条件和短按钮在不同屏宽下自动折行。
 */
public class FlowLayout extends ViewGroup {
    private int horizontalGap;
    private int verticalGap;
    private int gravity = Gravity.START;

    public FlowLayout(Context context) {
        super(context);
        float d = context.getResources().getDisplayMetrics().density;
        horizontalGap = Math.round(6 * d);
        verticalGap = Math.round(6 * d);
    }

    public void setGaps(int horizontalDp, int verticalDp) {
        float d = getResources().getDisplayMetrics().density;
        horizontalGap = Math.round(horizontalDp * d);
        verticalGap = Math.round(verticalDp * d);
    }

    /** 支持 START / CENTER_HORIZONTAL(或 CENTER) / END 三种整行对齐。 */
    public void setGravity(int gravity) {
        this.gravity = gravity;
        requestLayout();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int available = widthMode == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE / 4
                : widthSize - getPaddingLeft() - getPaddingRight();

        int rowWidth = 0;
        int rowHeight = 0;
        int totalHeight = 0;
        int maxRowWidth = 0;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            MarginLayoutParams lp = marginParams(child);
            int childWidthSpec = getChildMeasureSpec(widthMeasureSpec,
                    getPaddingLeft() + getPaddingRight() + lp.leftMargin + lp.rightMargin, lp.width);
            int childHeightSpec = getChildMeasureSpec(heightMeasureSpec,
                    getPaddingTop() + getPaddingBottom(), lp.height);
            child.measure(childWidthSpec, childHeightSpec);
            int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
            int ch = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
            if (rowWidth > 0 && rowWidth + horizontalGap + cw > available) {
                totalHeight += rowHeight + verticalGap;
                maxRowWidth = Math.max(maxRowWidth, rowWidth);
                rowWidth = cw;
                rowHeight = ch;
            } else {
                rowWidth += (rowWidth > 0 ? horizontalGap : 0) + cw;
                rowHeight = Math.max(rowHeight, ch);
            }
        }
        if (rowHeight > 0) totalHeight += rowHeight;
        maxRowWidth = Math.max(maxRowWidth, rowWidth);
        int measuredWidth = widthMode == MeasureSpec.EXACTLY ? widthSize
                : Math.min(widthSize + getPaddingLeft() + getPaddingRight(), maxRowWidth + getPaddingLeft() + getPaddingRight());
        setMeasuredDimension(resolveSize(measuredWidth, widthMeasureSpec),
                resolveSize(totalHeight + getPaddingTop() + getPaddingBottom(), heightMeasureSpec));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int available = r - l - getPaddingLeft() - getPaddingRight();
        int y = getPaddingTop();
        int count = getChildCount();
        int start = 0;
        while (start < count) {
            int end = start;
            int rowWidth = 0;
            int rowHeight = 0;
            while (end < count) {
                View child = getChildAt(end);
                if (child.getVisibility() == GONE) { end++; continue; }
                MarginLayoutParams lp = marginParams(child);
                int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
                int ch = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
                if (rowWidth > 0 && rowWidth + horizontalGap + cw > available) break;
                rowWidth += (rowWidth > 0 ? horizontalGap : 0) + cw;
                rowHeight = Math.max(rowHeight, ch);
                end++;
            }
            int rowLeft = getPaddingLeft();
            if (rowWidth < available) {
                if (gravity == Gravity.CENTER || gravity == Gravity.CENTER_HORIZONTAL) {
                    rowLeft += (available - rowWidth) / 2;
                } else if (gravity == Gravity.END || gravity == Gravity.RIGHT) {
                    rowLeft += available - rowWidth;
                }
            }
            int x = rowLeft;
            for (int i = start; i < end; i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == GONE) continue;
                MarginLayoutParams lp = marginParams(child);
                int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
                int left = x + lp.leftMargin;
                int top = y + lp.topMargin;
                child.layout(left, top, left + child.getMeasuredWidth(), top + child.getMeasuredHeight());
                x += cw + horizontalGap;
            }
            y += rowHeight + verticalGap;
            start = end;
        }
    }

    private static MarginLayoutParams marginParams(View child) {
        ViewGroup.LayoutParams raw = child.getLayoutParams();
        if (raw == null) {
            raw = new MarginLayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        if (raw instanceof MarginLayoutParams) return (MarginLayoutParams) raw;
        MarginLayoutParams mp = new MarginLayoutParams(raw.width, raw.height);
        child.setLayoutParams(mp);
        return mp;
    }

    @Override protected ViewGroup.LayoutParams generateDefaultLayoutParams() {
        return new MarginLayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    @Override public ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        if (p instanceof MarginLayoutParams) return p;
        return new MarginLayoutParams(p);
    }

    @Override protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof MarginLayoutParams;
    }

    public void addFlow(View child, int marginRightDp, int marginTopDp) {
        MarginLayoutParams lp = new MarginLayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        float d = getResources().getDisplayMetrics().density;
        lp.rightMargin = Math.round(marginRightDp * d);
        lp.topMargin = Math.round(marginTopDp * d);
        addView(child, lp);
    }
}