package com.luogen.xingyu;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** 自绘 UI 工具：颜色、字体、图标、开关、弹窗、列表行。全部不依赖 Material 控件。 */
public final class Ui {

    private Ui() {
    }

    // ---------------------------------------------------------------- 颜色

    public static boolean isDark(Context c) {
        String theme = Prefs.theme(c);
        if ("dark".equals(theme)) return true;
        if ("light".equals(theme)) return false;
        int mode = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static int bg(Context c) {
        return isDark(c) ? 0xFF0E1015 : 0xFFF4F5F7;
    }

    public static int card(Context c) {
        return isDark(c) ? 0xFF191C23 : 0xFFFFFFFF;
    }

    public static int bar(Context c) {
        return isDark(c) ? 0xFF14171D : 0xFFFFFFFF;
    }

    public static int pill(Context c) {
        return isDark(c) ? 0xFF23272F : 0xFFF1F2F5;
    }

    public static int text(Context c) {
        return isDark(c) ? 0xFFECEFF5 : 0xFF14171F;
    }

    public static int sub(Context c) {
        return isDark(c) ? 0xFF98A0B0 : 0xFF6E7685;
    }

    public static int dividerColor(Context c) {
        return isDark(c) ? 0xFF23262E : 0xFFE8EAEF;
    }

    public static int accent(Context c) {
        return isDark(c) ? 0xFF4C8CFF : 0xFF1B6BFF;
    }

    public static int accentSoft(Context c) {
        return isDark(c) ? 0x334C8CFF : 0x141B6BFF;
    }

    public static int danger(Context c) {
        return isDark(c) ? 0xFFFF6B6B : 0xFFE5484D;
    }

    public static int ok(Context c) {
        return isDark(c) ? 0xFF43D18B : 0xFF12A05C;
    }

    public static int warn(Context c) {
        return isDark(c) ? 0xFFF5B556 : 0xFFD98613;
    }

    public static int scrim(Context c) {
        return isDark(c) ? 0xAA000000 : 0x66000000;
    }

    // ---------------------------------------------------------------- 尺寸与字体

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static float px(Context c, float dpValue) {
        return dpValue * c.getResources().getDisplayMetrics().density;
    }

    public static float sp(Context c, float spValue) {
        float scale = Prefs.appFontScale(c) / 100f;
        return spValue * c.getResources().getDisplayMetrics().scaledDensity * scale;
    }

    public static Typeface typeface(Context c) {
        String path = Prefs.fontPath(c);
        if (!TextUtils.isEmpty(path)) {
            try {
                Typeface tf = Typeface.createFromFile(path);
                if (tf != null) return tf;
            } catch (Throwable ignore) {
            }
        }
        String preset = Prefs.fontPreset(c);
        switch (preset) {
            case "serif":
                return Typeface.SERIF;
            case "mono":
                return Typeface.MONOSPACE;
            case "light":
                return Typeface.create("sans-serif-light", Typeface.NORMAL);
            case "medium":
                return Typeface.create("sans-serif-medium", Typeface.NORMAL);
            default:
                return Typeface.DEFAULT;
        }
    }

    // ---------------------------------------------------------------- Drawable

    public static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static GradientDrawable roundStroke(int color, int strokeColor, float strokePx, float radiusPx) {
        GradientDrawable d = round(color, radiusPx);
        d.setStroke(Math.max(1, Math.round(strokePx)), strokeColor);
        return d;
    }

    public static GradientDrawable gradient(int from, int to, float radiusPx) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{from, to});
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static Drawable ripple(Context c, int color, float radiusPx) {
        Drawable content = round(color, radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(isDark(c) ? 0x33FFFFFF : 0x1A000000), content, null);
    }

    public static Drawable rippleOn(Drawable content, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    // ---------------------------------------------------------------- 基础控件

    public static TextView text(Context c, CharSequence s, float sizeSp, int color, boolean bold) {
        TextView tv = new TextView(c);
        tv.setText(s);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(c, sizeSp));
        tv.setTypeface(typeface(c), bold ? Typeface.BOLD : Typeface.NORMAL);
        tv.setIncludeFontPadding(false);
        tv.setLineSpacing(dp(c, 2), 1f);
        return tv;
    }

    public static TextView label(Context c, CharSequence s) {
        return text(c, s, 13.5f, sub(c), false);
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static View gap(Context c, float dpValue) {
        View v = new View(c);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(1, dp(c, dpValue));
        v.setLayoutParams(lp);
        return v;
    }

    public static View hgap(Context c, float dpValue) {
        View v = new View(c);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, dpValue), 1);
        v.setLayoutParams(lp);
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(dividerColor(c));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.5f)));
        lp.leftMargin = dp(c, 16);
        lp.rightMargin = dp(c, 16);
        v.setLayoutParams(lp);
        return v;
    }

    public static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
    }

    // ---------------------------------------------------------------- 图标

    /** 手绘图标，24 单位坐标，自动适配尺寸。 */
    public static final class IconView extends View {
        private String name;
        private int color;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public IconView(Context c, String name, int sizeDp, int color) {
            super(c);
            this.name = name;
            this.color = color;
            setLayoutParams(new ViewGroup.LayoutParams(Ui.dp(c, sizeDp), Ui.dp(c, sizeDp)));
        }

        public void setIconColor(int color) {
            this.color = color;
            invalidate();
        }

        public void setIconName(String name) {
            this.name = name;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight());
            float u = s / 24f;
            float offX = (getWidth() - s) / 2f;
            float offY = (getHeight() - s) / 2f;
            cv.save();
            cv.translate(offX, offY);
            paint.reset();
            paint.setAntiAlias(true);
            paint.setColor(color);
            paint.setStrokeWidth(2.1f * u);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            path.reset();
            switch (name) {
                case "back":
                    path.moveTo(14.5f * u, 5 * u);
                    path.lineTo(7 * u, 12 * u);
                    path.lineTo(14.5f * u, 19 * u);
                    cv.drawPath(path, paint);
                    break;
                case "forward":
                    path.moveTo(9.5f * u, 5 * u);
                    path.lineTo(17 * u, 12 * u);
                    path.lineTo(9.5f * u, 19 * u);
                    cv.drawPath(path, paint);
                    break;
                case "home":
                    path.moveTo(3.5f * u, 11 * u);
                    path.lineTo(12 * u, 4 * u);
                    path.lineTo(20.5f * u, 11 * u);
                    cv.drawPath(path, paint);
                    path.reset();
                    path.moveTo(6.5f * u, 10.5f * u);
                    path.lineTo(6.5f * u, 20 * u);
                    path.lineTo(17.5f * u, 20 * u);
                    path.lineTo(17.5f * u, 10.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "tabs":
                    drawRoundRect(cv, 3.5f * u, 5 * u, 21 * u, 19 * u, 2f * u);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawRoundRect(7 * u, 8.5f * u, 17.5f * u, 8.5f * u, 0.6f * u, 0.6f * u, paint);
                    break;
                case "menu":
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(12 * u, 5.6f * u, 1.9f * u, paint);
                    cv.drawCircle(12 * u, 12 * u, 1.9f * u, paint);
                    cv.drawCircle(12 * u, 18.4f * u, 1.9f * u, paint);
                    break;
                case "refresh":
                    cv.drawArc(new RectF(5 * u, 5 * u, 19 * u, 19 * u), -40, 290, false, paint);
                    paint.setStyle(Paint.Style.FILL);
                    path.moveTo(18.6f * u, 4.2f * u);
                    path.lineTo(19.6f * u, 10.4f * u);
                    path.lineTo(13.8f * u, 8.6f * u);
                    path.close();
                    cv.drawPath(path, paint);
                    break;
                case "close":
                    path.moveTo(6.5f * u, 6.5f * u);
                    path.lineTo(17.5f * u, 17.5f * u);
                    path.moveTo(17.5f * u, 6.5f * u);
                    path.lineTo(6.5f * u, 17.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "plus":
                    path.moveTo(12 * u, 5 * u);
                    path.lineTo(12 * u, 19 * u);
                    path.moveTo(5 * u, 12 * u);
                    path.lineTo(19 * u, 12 * u);
                    cv.drawPath(path, paint);
                    break;
                case "search":
                    cv.drawCircle(10.6f * u, 10.6f * u, 5.6f * u, paint);
                    path.moveTo(15 * u, 15 * u);
                    path.lineTo(20 * u, 20 * u);
                    cv.drawPath(path, paint);
                    break;
                case "star":
                case "star.fill":
                    drawStar(cv, u, "star.fill".equals(name));
                    break;
                case "download":
                    path.moveTo(12 * u, 4 * u);
                    path.lineTo(12 * u, 15 * u);
                    path.moveTo(7.5f * u, 11 * u);
                    path.lineTo(12 * u, 15.5f * u);
                    path.lineTo(16.5f * u, 11 * u);
                    path.moveTo(5 * u, 19.5f * u);
                    path.lineTo(19 * u, 19.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "history":
                    cv.drawCircle(12 * u, 12 * u, 8 * u, paint);
                    path.moveTo(12 * u, 7 * u);
                    path.lineTo(12 * u, 12 * u);
                    path.lineTo(16 * u, 14.2f * u);
                    cv.drawPath(path, paint);
                    break;
                case "settings":
                    cv.drawCircle(12 * u, 12 * u, 3.6f * u, paint);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.toRadians(i * 45);
                        float x1 = (float) (12 + Math.cos(a) * 6.4f) * u;
                        float y1 = (float) (12 + Math.sin(a) * 6.4f) * u;
                        float x2 = (float) (12 + Math.cos(a) * 8.6f) * u;
                        float y2 = (float) (12 + Math.sin(a) * 8.6f) * u;
                        float nx = (float) (x2 + Math.cos(a) * 1.4f) * u;
                        float ny = (float) (y2 + Math.sin(a) * 1.4f) * u;
                        path.reset();
                        path.moveTo(x1, y1);
                        path.lineTo(nx, ny);
                        cv.drawPath(path, paint);
                    }
                    break;
                case "shield":
                    path.moveTo(12 * u, 3.6f * u);
                    path.lineTo(19 * u, 6.4f * u);
                    path.lineTo(19 * u, 12.6f * u);
                    path.quadTo(19 * u, 18.4f * u, 12 * u, 20.6f * u);
                    path.quadTo(5 * u, 18.4f * u, 5 * u, 12.6f * u);
                    path.lineTo(5 * u, 6.4f * u);
                    path.close();
                    cv.drawPath(path, paint);
                    break;
                case "lock":
                    drawRoundRect(cv, 5.5f * u, 10.5f * u, 18.5f * u, 20 * u, 2.2f * u);
                    path.moveTo(8.2f * u, 10.5f * u);
                    path.lineTo(8.2f * u, 8 * u);
                    path.quadTo(12 * u, 3.4f * u, 15.8f * u, 8 * u);
                    path.lineTo(15.8f * u, 10.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "globe":
                    cv.drawCircle(12 * u, 12 * u, 8 * u, paint);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawRect(4.6f * u, 11.2f * u, 19.4f * u, 12.8f * u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    cv.drawOval(new RectF(8.2f * u, 4 * u, 15.8f * u, 20 * u), paint);
                    break;
                case "share":
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(18 * u, 5.6f * u, 2.4f * u, paint);
                    cv.drawCircle(6 * u, 12 * u, 2.4f * u, paint);
                    cv.drawCircle(18 * u, 18.4f * u, 2.4f * u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    path.moveTo(8.2f * u, 10.9f * u);
                    path.lineTo(15.8f * u, 6.7f * u);
                    path.moveTo(8.2f * u, 13.1f * u);
                    path.lineTo(15.8f * u, 17.3f * u);
                    cv.drawPath(path, paint);
                    break;
                case "split":
                    drawRoundRect(cv, 3 * u, 4.5f * u, 21 * u, 19.5f * u, 2f * u);
                    path.moveTo(12 * u, 4.5f * u);
                    path.lineTo(12 * u, 19.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "pip":
                    drawRoundRect(cv, 3 * u, 4.5f * u, 21 * u, 19.5f * u, 2f * u);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawRoundRect(12.5f * u, 11 * u, 20 * u, 18 * u, 1.2f * u, 1.2f * u, paint);
                    break;
                case "text":
                    paint.setTextSize(15 * u);
                    paint.setTypeface(Typeface.DEFAULT_BOLD);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawText("A", 2.4f * u, 18 * u, paint);
                    paint.setTextSize(11 * u);
                    cv.drawText("a", 13.2f * u, 18 * u, paint);
                    break;
                case "speak":
                    paint.setStyle(Paint.Style.FILL);
                    path.moveTo(4 * u, 9.5f * u);
                    path.lineTo(8 * u, 9.5f * u);
                    path.lineTo(12.5f * u, 5 * u);
                    path.lineTo(12.5f * u, 19 * u);
                    path.lineTo(8 * u, 14.5f * u);
                    path.lineTo(4 * u, 14.5f * u);
                    path.close();
                    cv.drawPath(path, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    cv.drawArc(new RectF(11 * u, 8 * u, 19 * u, 16 * u), -55, 110, false, paint);
                    cv.drawArc(new RectF(12.5f * u, 6 * u, 22 * u, 18 * u), -55, 110, false, paint);
                    break;
                case "code":
                    path.moveTo(8.5f * u, 7 * u);
                    path.lineTo(3.5f * u, 12 * u);
                    path.lineTo(8.5f * u, 17 * u);
                    path.moveTo(15.5f * u, 7 * u);
                    path.lineTo(20.5f * u, 12 * u);
                    path.lineTo(15.5f * u, 17 * u);
                    cv.drawPath(path, paint);
                    break;
                case "arrow.up":
                    path.moveTo(12 * u, 19 * u);
                    path.lineTo(12 * u, 6 * u);
                    path.moveTo(7 * u, 11 * u);
                    path.lineTo(12 * u, 6 * u);
                    path.lineTo(17 * u, 11 * u);
                    cv.drawPath(path, paint);
                    break;
                case "arrow.down":
                    path.moveTo(12 * u, 5 * u);
                    path.lineTo(12 * u, 18 * u);
                    path.moveTo(7 * u, 13 * u);
                    path.lineTo(12 * u, 18 * u);
                    path.lineTo(17 * u, 13 * u);
                    cv.drawPath(path, paint);
                    break;
                case "bookmark":
                    path.moveTo(6.5f * u, 4 * u);
                    path.lineTo(17.5f * u, 4 * u);
                    path.lineTo(17.5f * u, 20.5f * u);
                    path.lineTo(12 * u, 16 * u);
                    path.lineTo(6.5f * u, 20.5f * u);
                    path.close();
                    cv.drawPath(path, paint);
                    break;
                case "folder":
                    path.moveTo(3.5f * u, 7 * u);
                    path.lineTo(9.5f * u, 7 * u);
                    path.lineTo(11.5f * u, 9.2f * u);
                    path.lineTo(20.5f * u, 9.2f * u);
                    path.lineTo(20.5f * u, 18.5f * u);
                    path.lineTo(3.5f * u, 18.5f * u);
                    path.close();
                    cv.drawPath(path, paint);
                    break;
                case "trash":
                    drawRoundRect(cv, 5 * u, 6.5f * u, 19 * u, 19.5f * u, 2f * u);
                    path.moveTo(3.5f * u, 6.5f * u);
                    path.lineTo(20.5f * u, 6.5f * u);
                    path.moveTo(9 * u, 6.5f * u);
                    path.lineTo(9 * u, 4 * u);
                    path.lineTo(15 * u, 4 * u);
                    path.lineTo(15 * u, 6.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "edit":
                    path.moveTo(4 * u, 20 * u);
                    path.lineTo(5 * u, 15 * u);
                    path.lineTo(16.5f * u, 3.5f * u);
                    path.lineTo(20.5f * u, 7.5f * u);
                    path.lineTo(9 * u, 19 * u);
                    path.close();
                    cv.drawPath(path, paint);
                    break;
                case "check":
                    path.moveTo(5 * u, 12.5f * u);
                    path.lineTo(10 * u, 17.5f * u);
                    path.lineTo(19.5f * u, 6.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "chevron.right":
                    path.moveTo(9 * u, 5.5f * u);
                    path.lineTo(15.5f * u, 12 * u);
                    path.lineTo(9 * u, 18.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "incognito":
                    path.moveTo(12 * u, 19.6f * u);
                    path.cubicTo(4 * u, 19.6f * u, 3.4f * u, 12.5f * u, 6.2f * u, 8.6f * u);
                    path.cubicTo(8 * u, 6 * u, 16 * u, 6 * u, 17.8f * u, 8.6f * u);
                    path.cubicTo(20.6f * u, 12.5f * u, 20 * u, 19.6f * u, 12 * u, 19.6f * u);
                    path.close();
                    cv.drawPath(path, paint);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(9.4f * u, 12.6f * u, 1.2f * u, paint);
                    cv.drawCircle(14.6f * u, 12.6f * u, 1.2f * u, paint);
                    break;
                case "info":
                    cv.drawCircle(12 * u, 12 * u, 8.4f * u, paint);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(12 * u, 7.4f * u, 1.2f * u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    path.moveTo(12 * u, 11 * u);
                    path.lineTo(12 * u, 17 * u);
                    cv.drawPath(path, paint);
                    break;
                case "user":
                    cv.drawCircle(12 * u, 8 * u, 4 * u, paint);
                    path.moveTo(4.5f * u, 20.5f * u);
                    path.quadTo(12 * u, 12.6f * u, 19.5f * u, 20.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "image":
                    drawRoundRect(cv, 3.5f * u, 4.5f * u, 20.5f * u, 19.5f * u, 2f * u);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(8.4f * u, 9 * u, 1.6f * u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    path.moveTo(4.5f * u, 17.5f * u);
                    path.lineTo(10 * u, 11.5f * u);
                    path.lineTo(14 * u, 15.5f * u);
                    path.lineTo(17 * u, 12.5f * u);
                    path.lineTo(20 * u, 17.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "video":
                    drawRoundRect(cv, 3.5f * u, 5 * u, 20.5f * u, 19 * u, 2f * u);
                    paint.setStyle(Paint.Style.FILL);
                    path.moveTo(10 * u, 9 * u);
                    path.lineTo(16 * u, 12 * u);
                    path.lineTo(10 * u, 15 * u);
                    path.close();
                    cv.drawPath(path, paint);
                    break;
                case "music":
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(7.5f * u, 17.5f * u, 2.6f * u, paint);
                    cv.drawCircle(16.5f * u, 15.5f * u, 2.6f * u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    path.moveTo(10 * u, 17.5f * u);
                    path.lineTo(10 * u, 7 * u);
                    path.lineTo(19 * u, 5 * u);
                    path.lineTo(19 * u, 15.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "file":
                    path.moveTo(6 * u, 3.5f * u);
                    path.lineTo(14 * u, 3.5f * u);
                    path.lineTo(19 * u, 9 * u);
                    path.lineTo(19 * u, 20.5f * u);
                    path.lineTo(6 * u, 20.5f * u);
                    path.close();
                    cv.drawPath(path, paint);
                    path.moveTo(14 * u, 3.5f * u);
                    path.lineTo(14 * u, 9 * u);
                    path.lineTo(19 * u, 9 * u);
                    cv.drawPath(path, paint);
                    break;
                case "link":
                    path.moveTo(9 * u, 14.5f * u);
                    path.lineTo(15 * u, 9.5f * u);
                    cv.drawPath(path, paint);
                    cv.drawRoundRect(6 * u, 12.5f * u, 12 * u, 19 * u, 3 * u, 3 * u, paint);
                    cv.drawRoundRect(12 * u, 5 * u, 18 * u, 11.5f * u, 3 * u, 3 * u, paint);
                    break;
                case "backup":
                    drawRoundRect(cv, 3.5f * u, 8 * u, 20.5f * u, 20.5f * u, 2f * u);
                    path.moveTo(12 * u, 3 * u);
                    path.lineTo(12 * u, 12.5f * u);
                    path.moveTo(8.5f * u, 9 * u);
                    path.lineTo(12 * u, 12.5f * u);
                    path.lineTo(15.5f * u, 9 * u);
                    cv.drawPath(path, paint);
                    break;
                case "restore":
                    drawRoundRect(cv, 3.5f * u, 8 * u, 20.5f * u, 20.5f * u, 2f * u);
                    path.moveTo(12 * u, 12.5f * u);
                    path.lineTo(12 * u, 3 * u);
                    path.moveTo(8.5f * u, 6.5f * u);
                    path.lineTo(12 * u, 3 * u);
                    path.lineTo(15.5f * u, 6.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "weather":
                    cv.drawCircle(9 * u, 9 * u, 3.6f * u, paint);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.toRadians(i * 45);
                        path.moveTo((float) (9 + Math.cos(a) * 4.7f) * u, (float) (9 + Math.sin(a) * 4.7f) * u);
                        path.lineTo((float) (9 + Math.cos(a) * 6.2f) * u, (float) (9 + Math.sin(a) * 6.2f) * u);
                    }
                    cv.drawPath(path, paint);
                    path.reset();
                    path.moveTo(8 * u, 16.5f * u);
                    path.quadTo(8 * u, 20.5f * u, 12 * u, 20.5f * u);
                    path.lineTo(17 * u, 20.5f * u);
                    path.quadTo(21 * u, 20.5f * u, 21 * u, 16.8f * u);
                    path.quadTo(21 * u, 13 * u, 17 * u, 13 * u);
                    path.quadTo(15.5f * u, 9.6f * u, 12 * u, 11 * u);
                    path.quadTo(9 * u, 11.8f * u, 8 * u, 16.5f * u);
                    path.close();
                    cv.drawPath(path, paint);
                    break;
                case "more":
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(6 * u, 12 * u, 1.9f * u, paint);
                    cv.drawCircle(12 * u, 12 * u, 1.9f * u, paint);
                    cv.drawCircle(18 * u, 12 * u, 1.9f * u, paint);
                    break;
                case "copy":
                    drawRoundRect(cv, 4 * u, 4 * u, 16 * u, 16 * u, 2f * u);
                    path.moveTo(8.5f * u, 18 * u);
                    path.lineTo(8.5f * u, 20.5f * u);
                    path.lineTo(20.5f * u, 20.5f * u);
                    path.lineTo(20.5f * u, 8.5f * u);
                    path.lineTo(18 * u, 8.5f * u);
                    cv.drawPath(path, paint);
                    break;
                case "qr":
                    drawSquare(cv, 3.5f * u, 3.5f * u, 9.4f * u, 9.4f * u);
                    drawSquare(cv, 3.5f * u, 3.5f * u, 9.4f * u, 9.4f * u);
                    break;
                case "eye":
                    path.moveTo(2.5f * u, 12 * u);
                    path.quadTo(12 * u, 3 * u, 21.5f * u, 12 * u);
                    path.quadTo(12 * u, 21 * u, 2.5f * u, 12 * u);
                    path.close();
                    cv.drawPath(path, paint);
                    cv.drawCircle(12 * u, 12 * u, 2.6f * u, paint);
                    break;
                case "filter":
                    path.moveTo(3.5f * u, 5 * u);
                    path.lineTo(20.5f * u, 5 * u);
                    path.lineTo(13.6f * u, 13 * u);
                    path.lineTo(13.6f * u, 20 * u);
                    path.lineTo(10.4f * u, 17.4f * u);
                    path.lineTo(10.4f * u, 13 * u);
                    path.close();
                    cv.drawPath(path, paint);
                    break;
                case "android":
                    drawRoundRect(cv, 5.4f * u, 8.6f * u, 18.6f * u, 17.2f * u, 3f * u);
                    path.moveTo(9.2f * u, 8.6f * u);
                    path.lineTo(7.8f * u, 5.6f * u);
                    path.moveTo(14.8f * u, 8.6f * u);
                    path.lineTo(16.2f * u, 5.6f * u);
                    cv.drawPath(path, paint);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(9.8f * u, 12.4f * u, 1.15f * u, paint);
                    cv.drawCircle(14.2f * u, 12.4f * u, 1.15f * u, paint);
                    cv.drawRoundRect(9.2f * u, 15.2f * u, 14.8f * u, 15.9f * u, 0.35f * u, 0.35f * u, paint);
                    break;
                default:
                    cv.drawCircle(12 * u, 12 * u, 8 * u, paint);
                    break;
            }
            cv.restore();
        }

        private void drawRoundRect(Canvas cv, float l, float t, float r, float b, float rad) {
            cv.drawRoundRect(l, t, r, b, rad, rad, paint);
        }

        private void drawSquare(Canvas cv, float l, float t, float w, float h) {
            cv.drawRoundRect(l, t, l + w, t + h, 1.4f * (getWidth() / 24f), 1.4f * (getWidth() / 24f), paint);
        }

        private void drawStar(Canvas cv, float u, boolean filled) {
            if (filled) paint.setStyle(Paint.Style.FILL);
            Path p = new Path();
            for (int i = 0; i < 5; i++) {
                double a = Math.toRadians(-90 + i * 72);
                double b = Math.toRadians(-90 + i * 72 + 36);
                float x1 = (float) (12 + Math.cos(a) * 8.2) * u;
                float y1 = (float) (12 + Math.sin(a) * 8.2) * u;
                float x2 = (float) (12 + Math.cos(b) * 3.4) * u;
                float y2 = (float) (12 + Math.sin(b) * 3.4) * u;
                if (i == 0) p.moveTo(x1, y1);
                else p.lineTo(x1, y1);
                p.lineTo(x2, y2);
            }
            p.close();
            cv.drawPath(p, paint);
        }
    }

    public static IconView icon(Context c, String name, float sizeDp, int color) {
        return new IconView(c, name, (int) sizeDp, color);
    }

    // ---------------------------------------------------------------- 按钮

    public static FrameLayout iconButton(Context c, String name, float sizeDp, int color, View.OnClickListener l) {
        FrameLayout box = new FrameLayout(c);
        int touch = dp(c, 44);
        box.setLayoutParams(new LinearLayout.LayoutParams(touch, touch));
        Drawable bg = new RippleDrawable(ColorStateList.valueOf(isDark(c) ? 0x33FFFFFF : 0x14000000), null, null);
        box.setBackground(bg);
        IconView iv = new IconView(c, name, (int) sizeDp, color);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp));
        ilp.gravity = Gravity.CENTER;
        box.addView(iv, ilp);
        if (l != null) box.setOnClickListener(l);
        return box;
    }

    /** 带角标的按钮（标签数量）。 */
    public static FrameLayout badgeButton(Context c, String name, float sizeDp, int color, View.OnClickListener l, String badge) {
        FrameLayout box = iconButton(c, name, sizeDp, color, l);
        if (!TextUtils.isEmpty(badge)) {
            TextView tv = text(c, badge, 10.5f, 0xFFFFFFFF, true);
            tv.setGravity(Gravity.CENTER);
            tv.setBackground(round(accent(c), dp(c, 8)));
            tv.setPadding(dp(c, 4.5f), dp(c, 0.8f), dp(c, 4.5f), dp(c, 0.8f));
            tv.setMinWidth(dp(c, 16));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.CENTER;
            lp.topMargin = dp(c, 3);
            lp.leftMargin = dp(c, 12);
            box.addView(tv, lp);
            tv.setTag("badge");
        }
        return box;
    }

    public static void updateBadge(FrameLayout box, String badge, Context c) {
        View old = box.findViewWithTag("badge");
        if (old != null) box.removeView(old);
        if (TextUtils.isEmpty(badge)) return;
        TextView tv = text(c, badge, 10.5f, 0xFFFFFFFF, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(round(accent(c), dp(c, 8)));
        tv.setPadding(dp(c, 4.5f), dp(c, 0.8f), dp(c, 4.5f), dp(c, 0.8f));
        tv.setMinWidth(dp(c, 16));
        tv.setTag("badge");
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        lp.topMargin = dp(c, 3);
        lp.leftMargin = dp(c, 12);
        box.addView(tv, lp);
    }

    public static TextView textButton(Context c, String label, boolean primary, View.OnClickListener l) {
        TextView tv = text(c, label, 14.5f, primary ? accent(c) : (isDark(c) ? 0xFFB9C0CE : 0xFF6E7685), primary);
        tv.setPadding(dp(c, 14), dp(c, 9), dp(c, 14), dp(c, 9));
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(new RippleDrawable(ColorStateList.valueOf(isDark(c) ? 0x33FFFFFF : 0x14000000), null, null));
        if (l != null) tv.setOnClickListener(l);
        return tv;
    }

    // ---------------------------------------------------------------- 自绘开关

    public static final class XySwitch extends View {
        private boolean checked;
        private float anim;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private OnChanged listener;

        public XySwitch(Context c, boolean checked) {
            super(c);
            this.checked = checked;
            this.anim = checked ? 1f : 0f;
            setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 26)));
        }

        public boolean isChecked() {
            return checked;
        }

        public void setChecked(boolean v, boolean animate) {
            checked = v;
            if (animate) {
                animate().cancel();
                animate().alpha(1f).setDuration(0);
                post(() -> {
                    float from = anim;
                    float to = v ? 1f : 0f;
                    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(from, to);
                    a.setDuration(160);
                    a.setInterpolator(new DecelerateInterpolator());
                    a.addUpdateListener(an -> {
                        anim = (float) an.getAnimatedValue();
                        invalidate();
                    });
                    a.start();
                });
            } else {
                anim = v ? 1f : 0f;
                invalidate();
            }
        }

        public void setOnChanged(OnChanged l) {
            listener = l;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_UP) {
                checked = !checked;
                float from = anim;
                float to = checked ? 1f : 0f;
                android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(from, to);
                a.setDuration(150);
                a.addUpdateListener(an -> {
                    anim = (float) an.getAnimatedValue();
                    invalidate();
                });
                a.start();
                if (listener != null) listener.onChanged(this, checked);
                performClick();
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
            return super.onTouchEvent(e);
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth();
            float h = getHeight();
            float r = h / 2f;
            int trackOff = isDark() ? 0xFF2C3038 : 0xFFE3E7EF;
            paint.setColor(blend(trackOff, 0xFF2F6BFF));
            cv.drawRoundRect(0, 0, w, h, r, r, paint);
            float cx = r + anim * (w - 2 * r);
            paint.setColor(0x22000000);
            cv.drawCircle(cx, r + r * 0.16f, r - Ui.dp(getContext(), 2.2f), paint);
            paint.setColor(isDark() ? 0xFFE9EDF5 : 0xFFFFFFFF);
            cv.drawCircle(cx, r - r * 0.05f, r - Ui.dp(getContext(), 2.4f), paint);
        }

        private boolean isDark() {
            return Ui.isDark(getContext());
        }

        private int blend(int from, int to) {
            float t = anim;
            int a = (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
            int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t);
            int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t);
            int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
            return Color.argb(a, r, g, b);
        }
    }

    public interface OnChanged {
        void onChanged(XySwitch v, boolean checked);
    }

    // ---------------------------------------------------------------- 进度条

    public static final class ProgressLine extends View {
        private float fraction;
        private boolean visible;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public ProgressLine(Context c) {
            super(c);
            setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 2.5f)));
            paint.setColor(Ui.accent(c));
        }

        public void setFraction(float f) {
            fraction = Math.max(0f, Math.min(1f, f));
            visible = f > 0 && f < 1;
            setVisibility(visible ? VISIBLE : INVISIBLE);
            invalidate();
        }

        public void reset() {
            fraction = 0;
            visible = false;
            setVisibility(INVISIBLE);
        }

        @Override
        protected void onDraw(Canvas cv) {
            cv.drawRect(0, 0, getWidth() * fraction, getHeight(), paint);
        }
    }

    // ---------------------------------------------------------------- 弹窗

    public static final class SheetItem {
        public final String label;
        public final String icon;
        public final Runnable action;
        public final int tint;
        public boolean enabled = true;

        public SheetItem(String label, String icon, Runnable action) {
            this(label, icon, action, 0);
        }

        public SheetItem(String label, String icon, Runnable action, int tint) {
            this.label = label;
            this.icon = icon;
            this.action = action;
            this.tint = tint;
        }
    }

    private static Dialog baseDialog(Context c, View content, boolean bottom) {
        Dialog d = new Dialog(c);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(content);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.42f);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (bottom) w.setGravity(Gravity.BOTTOM);
        }
        return d;
    }

    public static void sheet(BaseActivity a, String title, String subtitle, List<SheetItem> items) {
        sheet(a, title, subtitle, items, null);
    }

    public static void sheet(BaseActivity a, String title, String subtitle, List<SheetItem> items,
                            Runnable onBack) {
        Context c = a;
        LinearLayout box = col(c);
        box.setBackground(round(card(c), dp(c, 22)));
        box.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 20));

        // 顶部横杠：既是视觉抓手，也支持向下拖动关闭（不再只能按系统返回）
        FrameLayout handleBox = new FrameLayout(c);
        handleBox.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 26)));
        View handle = new View(c);
        handle.setBackground(round(isDark(c) ? 0x33FFFFFF : 0x22000000, dp(c, 2)));
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(dp(c, 34), dp(c, 4));
        hlp.gravity = Gravity.CENTER;
        handleBox.addView(handle, hlp);
        box.addView(handleBox);

        Dialog[] dialogRef = new Dialog[1];
        float[] downY = new float[1];
        float[] downX = new float[1];
        handleBox.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downY[0] = e.getRawY();
                    downX[0] = e.getRawX();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dy = e.getRawY() - downY[0];
                    float dx = Math.abs(e.getRawX() - downX[0]);
                    if (dy > dp(c, 4) && dy > dx) {
                        box.setTranslationY(dy);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    float dy = box.getTranslationY();
                    if (dy > dp(c, 78) && dialogRef[0] != null) {
                        box.animate().translationY(box.getHeight() + dp(c, 40)).alpha(0f)
                                .setDuration(170).withEndAction(() -> {
                                    if (dialogRef[0] != null) dialogRef[0].dismiss();
                                }).start();
                    } else {
                        box.animate().translationY(0f).alpha(1f).setDuration(150).start();
                    }
                    return true;
                }
            }
            return false;
        });

        if (!TextUtils.isEmpty(title)) {
            TextView t = text(c, title, 17f, text(c), true);
            t.setPadding(dp(c, 12), dp(c, 2), dp(c, 12), dp(c, 2));
            box.addView(t);
        }
        if (!TextUtils.isEmpty(subtitle)) {
            TextView s = text(c, subtitle, 11.5f, sub(c), false);
            s.setPadding(dp(c, 12), dp(c, 3), dp(c, 12), dp(c, 8));
            box.addView(s);
        }
        box.addView(gap(c, 6));

        LinearLayout grid = col(c);
        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % 4 == 0) {
                row = row(c);
                row.setPadding(dp(c, 2), 0, dp(c, 2), 0);
                grid.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            row.addView(sheetCell(c, items.get(i), () -> {
                a.dismissSheet();
            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        box.addView(grid);
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        sv.addView(box);
        Dialog d = baseDialog(c, sv, true);
        d.setCanceledOnTouchOutside(true);
        dialogRef[0] = d;
        a.showCustomDialog(d);
        if (onBack != null) a.setSheetBack(onBack);
    }

    private static View sheetCell(Context c, SheetItem item, Runnable dismiss) {
        LinearLayout cell = col(c);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(c, 4), dp(c, 9), dp(c, 4), dp(c, 9));
        cell.setBackground(new RippleDrawable(ColorStateList.valueOf(isDark(c) ? 0x33FFFFFF : 0x0F000000), null, null));
        FrameLayout circle = new FrameLayout(c);
        int sz = dp(c, 46);
        circle.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        // 所有菜单统一使用中性底色，不用高饱和强调色，避免一格格蓝色按钮显得突兀
        circle.setBackground(round(pill(c), dp(c, 14)));
        IconView iv = new IconView(c, item.icon, 22, isDark(c) ? 0xFFDCE2EC : 0xFF2A2F3A);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(c, 22), dp(c, 22));
        ilp.gravity = Gravity.CENTER;
        circle.addView(iv, ilp);
        cell.addView(circle);
        TextView tv = text(c, item.label, 12f, item.enabled ? text(c) : sub(c), false);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setMaxLines(1);
        tv.setAutoSizeTextTypeUniformWithConfiguration(9, 12, 1, TypedValue.COMPLEX_UNIT_SP);
        tv.setPadding(0, dp(c, 6), 0, 0);
        cell.addView(tv);
        cell.setOnClickListener(v -> {
            if (!item.enabled) {
                toast(c, item.label + "：" + T.t(c, "暂不可用"));
                return;
            }
            if (dismiss != null) dismiss.run();
            if (item.action != null) item.action.run();
        });
        return cell;
    }

    public interface OnText {
        void onText(String s);
    }

    public interface OnIndex {
        void onIndex(int i);
    }

    private static LinearLayout cardBox(Context c) {
        LinearLayout box = col(c);
        box.setBackground(round(card(c), dp(c, 18)));
        box.setPadding(dp(c, 20), dp(c, 18), dp(c, 20), dp(c, 12));
        return box;
    }

    public static void alert(BaseActivity a, String title, String message, String positive, Runnable onPositive, String negative) {
        Context c = a;
        LinearLayout box = cardBox(c);
        if (!TextUtils.isEmpty(title)) {
            box.addView(text(c, title, 16.5f, text(c), true));
            box.addView(gap(c, 8));
        }
        if (!TextUtils.isEmpty(message)) {
            TextView m = text(c, message, 13.5f, sub(c), false);
            m.setLineSpacing(dp(c, 3), 1f);
            ScrollView sv = new ScrollView(c);
            sv.addView(m);
            box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout btns = row(c);
        btns.setGravity(Gravity.END);
        btns.setPadding(0, dp(c, 8), 0, 0);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        box.addView(btns, blp);
        if (!TextUtils.isEmpty(negative)) {
            btns.addView(textButton(c, negative, false, v -> a.dismissSheet()));
        }
        btns.addView(textButton(c, positive, true, v -> {
            a.dismissSheet();
            if (onPositive != null) onPositive.run();
        }));
        Dialog d = baseDialog(c, box, false);
        a.showCustomDialog(d);
    }

    public static void confirm(BaseActivity a, String title, String message, Runnable onYes) {
        alert(a, title, message, T.t(a, "确定"), onYes, T.t(a, "取消"));
    }

    public static void prompt(BaseActivity a, String title, String defaultValue, OnText cb) {
        prompt(a, title, defaultValue, "", cb);
    }

    public static void prompt(BaseActivity a, String title, String defaultValue, String hint, OnText cb) {
        Context c = a;
        LinearLayout box = cardBox(c);
        if (!TextUtils.isEmpty(title)) {
            box.addView(text(c, title, 16.5f, text(c), true));
            box.addView(gap(c, 12));
        }
        EditText et = new EditText(c);
        et.setText(defaultValue == null ? "" : defaultValue);
        et.setHint(hint);
        et.setSingleLine(true);
        et.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(c, 14));
        et.setTextColor(text(c));
        et.setHintTextColor(sub(c));
        et.setBackground(round(pill(c), dp(c, 12)));
        et.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        et.setTypeface(typeface(c));
        box.addView(et);
        LinearLayout btns = row(c);
        btns.setGravity(Gravity.END);
        btns.setPadding(0, dp(c, 10), 0, 0);
        box.addView(btns);
        btns.addView(textButton(c, T.t(c, "取消"), false, v -> a.dismissSheet()));
        btns.addView(textButton(c, T.t(c, "确定"), true, v -> {
            String s = et.getText().toString();
            a.dismissSheet();
            if (cb != null) cb.onText(s);
        }));
        Dialog d = baseDialog(c, box, false);
        d.setOnShowListener(x -> {
            et.requestFocus();
            Window w = d.getWindow();
            if (w != null) w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        });
        a.showCustomDialog(d);
    }

    public static void choice(BaseActivity a, String title, String[] items, int checked, OnIndex cb) {
        Context c = a;
        LinearLayout box = col(c);
        box.setBackground(round(card(c), dp(c, 20)));
        box.setPadding(dp(c, 8), dp(c, 14), dp(c, 8), dp(c, 10));
        if (!TextUtils.isEmpty(title)) {
            TextView t = text(c, title, 16f, text(c), true);
            t.setPadding(dp(c, 14), 0, dp(c, 14), dp(c, 8));
            box.addView(t);
        }
        ScrollView sv = new ScrollView(c);
        LinearLayout list = col(c);
        sv.addView(list);
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            LinearLayout row = row(c);
            row.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(isDark(c) ? 0x22FFFFFF : 0x0F000000), null, null));
            TextView tv = text(c, items[i], 14.5f, text(c), false);
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (i == checked) {
                row.addView(new IconView(c, "check", 18, accent(c)));
            }
            row.setOnClickListener(v -> {
                a.dismissSheet();
                if (cb != null) cb.onIndex(idx);
            });
            list.addView(row);
            if (i < items.length - 1) list.addView(divider(c));
        }
        box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        if (items.length > 8) {
            // 高度受限，避免整屏铺满
            sv.getLayoutParams().height = dp(c, 420);
        }
        box.addView(textButton(c, T.t(c, "取消"), false, v -> a.dismissSheet()));
        Dialog d = baseDialog(c, box, true);
        a.showCustomDialog(d);
    }

    public static void toast(Context c, String msg) {
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- 设置行 / 列表行

    public static LinearLayout settingRow(Context c, String icon, String title, String subtitle,
                                          View right, View.OnClickListener click) {
        LinearLayout row = row(c);
        row.setPadding(dp(c, 16), dp(c, 13), dp(c, 14), dp(c, 13));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(isDark(c) ? 0x1FFFFFFF : 0x0A000000), null, null));
        if (!TextUtils.isEmpty(icon)) {
            FrameLayout circle = new FrameLayout(c);
            circle.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 34), dp(c, 34)));
            circle.setBackground(round(pill(c), dp(c, 11)));
            IconView iv = new IconView(c, icon, 19, isDark(c) ? 0xFFD6DCE8 : 0xFF404855);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(c, 19), dp(c, 19));
            ilp.gravity = Gravity.CENTER;
            circle.addView(iv, ilp);
            row.addView(circle);
            row.addView(hgap(c, 12));
        }
        LinearLayout textCol = col(c);
        TextView t = text(c, title, 14.5f, text(c), false);
        textCol.addView(t);
        if (!TextUtils.isEmpty(subtitle)) {
            TextView s = text(c, subtitle, 11.5f, sub(c), false);
            s.setPadding(0, dp(c, 3), 0, 0);
            s.setMaxLines(2);
            textCol.addView(s);
        }
        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (right == null) {
            right = new IconView(c, "chevron.right", 16, isDark(c) ? 0xFF555C6B : 0xFFC2C7D2);
        }
        row.addView(right);
        if (click != null) row.setOnClickListener(click);
        return row;
    }

    /** 列表卡片的一行。 */
    public static LinearLayout listRow(Context c, View leading, String title, String subtitle,
                                       View.OnClickListener click, View.OnLongClickListener longClick) {
        LinearLayout row = row(c);
        row.setPadding(dp(c, 14), dp(c, 11), dp(c, 14), dp(c, 11));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(isDark(c) ? 0x1FFFFFFF : 0x0A000000), null, null));
        if (leading != null) {
            row.addView(leading);
            row.addView(hgap(c, 12));
        }
        LinearLayout tc = col(c);
        TextView t = text(c, title, 14.5f, text(c), false);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        tc.addView(t);
        if (!TextUtils.isEmpty(subtitle)) {
            TextView s = text(c, subtitle, 11.5f, sub(c), false);
            s.setSingleLine(true);
            s.setEllipsize(TextUtils.TruncateAt.END);
            s.setPadding(0, dp(c, 2), 0, 0);
            tc.addView(s);
        }
        row.addView(tc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (click != null) row.setOnClickListener(click);
        if (longClick != null) row.setOnLongClickListener(longClick);
        return row;
    }

    public static FrameLayout cardWrap(Context c) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(round(card(c), dp(c, 16)));
        return f;
    }

    public static TextView sectionTitle(Context c, String s) {
        TextView tv = text(c, s, 12f, sub(c), false);
        tv.setLetterSpacing(0.06f);
        tv.setPadding(dp(c, 20), dp(c, 18), dp(c, 20), dp(c, 8));
        return tv;
    }

    /** 图片/视频/音频/APK 等文件缩略占位。 */
    public static View fileBadge(Context c, String ext, int color) {
        FrameLayout box = new FrameLayout(c);
        int size = dp(c, 40);
        box.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        String e = ext == null ? "" : ext.toLowerCase();
        if ("apk".equals(e)) {
            box.setBackground(round(0xFF2FA84F, dp(c, 11)));
            IconView droid = new IconView(c, "android", 22, 0xFFFFFFFF);
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(dp(c, 22), dp(c, 22));
            dlp.gravity = Gravity.CENTER;
            box.addView(droid, dlp);
            return box;
        }
        box.setBackground(round(color, dp(c, 11)));
        TextView tv = text(c, e.isEmpty() ? "file" : e, 10.5f, 0xFFFFFFFF, true);
        tv.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        box.addView(tv, lp);
        return box;
    }

    public static int extColor(String ext) {
        String e = ext == null ? "" : ext.toLowerCase();
        switch (e) {
            case "pdf":
                return 0xFFE5484D;
            case "doc":
            case "docx":
                return 0xFF3A6FD8;
            case "xls":
            case "xlsx":
                return 0xFF1F9D55;
            case "ppt":
            case "pptx":
                return 0xFFE8843C;
            case "zip":
            case "rar":
            case "7z":
            case "tar":
            case "gz":
                return 0xFF7A5AF8;
            case "apk":
                return 0xFF2AA36B;
            case "txt":
            case "md":
                return 0xFF6E7685;
            case "html":
                return 0xFF0E8B9B;
            case "mp3":
            case "wav":
            case "flac":
            case "m4a":
            case "aac":
            case "ogg":
            case "opus":
                return 0xFF9A6BE0;
            case "mp4":
            case "mkv":
            case "mov":
            case "webm":
            case "avi":
            case "flv":
                return 0xFFD0538A;
            default:
                return 0xFF8A93A3;
        }
    }

    public static String extOf(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return "";
        return name.substring(dot + 1).toLowerCase();
    }

    /** 圆形头像：首字 + 渐变。 */
    public static View avatar(Context c, String name, float sizeDp) {
        FrameLayout f = new FrameLayout(c);
        int s = dp(c, sizeDp);
        f.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        f.setBackground(round(0xFF3B6FE0, s / 2f));
        String ch = TextUtils.isEmpty(name) ? "星" : name.substring(0, 1);
        TextView tv = text(c, ch, sizeDp * 0.42f, 0xFFFFFFFF, true);
        tv.setGravity(Gravity.CENTER);
        f.addView(tv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return f;
    }

    public static int statusBarHeight(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 24);
    }

    public static void applySystemBars(Activity a) {
        Window w = a.getWindow();
        w.setStatusBarColor(bg(a));
        w.setNavigationBarColor(bg(a));
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (!isDark(a)) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);
    }

    /** 圆角裁剪器。 */
    public static Drawable clip(Drawable d, float radiusPx) {
        return new RoundedDrawable(d, radiusPx);
    }

    private static final class RoundedDrawable extends Drawable {
        private final Drawable inner;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path clip = new Path();

        RoundedDrawable(Drawable inner, float radius) {
            this.inner = inner;
            this.radius = radius;
        }

        private final float radius;

        @Override
        public void draw(Canvas canvas) {
            rect.set(getBounds());
            clip.reset();
            clip.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            inner.setBounds(getBounds());
            inner.draw(canvas);
            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
            inner.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            inner.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
