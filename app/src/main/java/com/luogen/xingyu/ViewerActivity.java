package com.luogen.xingyu;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.VideoView;

import com.luogen.xingyu.Ui.IconView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** 内置图片/视频查看器：图片可缩放，视频直接播放，不跳出浏览器。 */
public class ViewerActivity extends BaseActivity {

    public static final String EXTRA_URL = "url";
    public static final String EXTRA_MIME = "mime";
    public static final String EXTRA_TITLE = "title";

    private FrameLayout stage;
    private TextView status;
    private String url;
    private String mime;
    private File file;
    private Bitmap bitmap;
    private VideoView videoView;
    private ZoomView zoom;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        url = getIntent().getStringExtra(EXTRA_URL);
        mime = getIntent().getStringExtra(EXTRA_MIME);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (TextUtils.isEmpty(url)) {
            finish();
            return;
        }
        if (TextUtils.isEmpty(mime)) mime = guessMime(url);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B0C0F);
        setContentView(root);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(0xCC111318);
        bar.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4));
        paddingStatusBar(bar);
        bar.addView(Ui.iconButton(this, "back", 18, 0xFFF2F4F8, v -> finish()));
        TextView tv = Ui.text(this, TextUtils.isEmpty(title) ? T.t(this, "预览") : title,
                14, 0xFFF2F4F8, true);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        bar.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(Ui.iconButton(this, "download", 17, 0xFFF2F4F8, v -> saveFile()));
        bar.addView(Ui.iconButton(this, "share", 17, 0xFFF2F4F8, v -> share()));
        bar.addView(Ui.iconButton(this, "globe", 17, 0xFFF2F4F8, v -> openExternal()));
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        stage = new FrameLayout(this);
        stage.setBackgroundColor(0xFF0B0C0F);
        root.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1f));

        status = Ui.text(this, T.t(this, "正在加载…"), 12, 0xFFB9C0CC, false);
        status.setGravity(Gravity.CENTER);
        stage.addView(status, new FrameLayout.LayoutParams(-1, -1));

        if (isImage(mime)) showImage();
        else showMedia();
    }

    private void showImage() {
        zoom = new ZoomView(this);
        stage.addView(zoom, new FrameLayout.LayoutParams(-1, -1));
        final String referer = getIntent().getStringExtra("referer");
        App.io.execute(() -> {
            file = new File(getCacheDir(), "view-" + Integer.toHexString(url.hashCode())
                    + "." + extOf(url));
            boolean ok = Net.downloadTo(this, url, file, referer);
            Bitmap bm = ok ? Net.bitmap(this, url, 2400) : null;
            runOnUiThread(() -> {
                if (bm == null) {
                    status.setText(T.t(this, "图片加载失败，可尝试用其他应用打开"));
                    return;
                }
                bitmap = bm;
                zoom.setBitmap(bm);
                status.setVisibility(View.GONE);
            });
        });
    }

    private void showMedia() {
        videoView = new VideoView(this);
        stage.addView(videoView, new FrameLayout.LayoutParams(-1, -1));
        MediaController mc = new MediaController(this);
        mc.setAnchorView(videoView);
        videoView.setMediaController(mc);
        videoView.setOnPreparedListener(mp -> {
            status.setVisibility(View.GONE);
            try {
                mp.setLooping(false);
            } catch (Throwable ignore) {
            }
            videoView.start();
        });
        videoView.setOnErrorListener((mp, what, extra) -> {
            status.setText(T.t(this, "无法直接播放，可用其他应用打开"));
            status.setVisibility(View.VISIBLE);
            return true;
        });
        try {
            videoView.setVideoURI(Uri.parse(url));
        } catch (Throwable t) {
            status.setText(T.t(this, "无法直接播放，可用其他应用打开"));
        }
    }

    private void saveFile() {
        if (isImage(mime)) {
            if (file == null || !file.exists()) {
                toast(T.t(this, "图片还没下载完成"));
                return;
            }
            App.io.execute(() -> {
                try {
                    File out = Files.uniqueFile(Files.downloadsDir(this),
                            "image-" + System.currentTimeMillis() + "." + extOf(url));
                    copy(file, out);
                    runOnUiThread(() -> {
                        toast(T.t(this, "已保存到下载目录"));
                        Notify.downloadDone(this, 11, out.getName(), out.getAbsolutePath(), mime, null);
                    });
                } catch (Throwable t) {
                    runOnUiThread(() -> toast(T.t(this, "保存失败")));
                }
            });
            return;
        }
        final String name = Hosts.safeName(Hosts.nameFromUrl(url));
        Downloads.start(this, url, name, mime, 0, getIntent().getStringExtra("referer"));
        toast(T.t(this, "已加入下载队列"));
    }

    private void share() {
        if (file != null && file.exists()) {
            Files.start(this, Files.shareIntent(this, file.getAbsolutePath(), mime));
        } else {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, url);
            try {
                startActivity(Intent.createChooser(i, T.t(this, "分享")));
            } catch (Throwable ignore) {
            }
        }
    }

    private void openExternal() {
        if (file != null && file.exists()) {
            if (Files.start(this, Files.openIntent(this, file.getAbsolutePath(), mime))) return;
        }
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            startActivity(i);
        } catch (Throwable t) {
            toast(T.t(this, "没有可打开该文件的应用"));
        }
    }

    private static void copy(File src, File dst) throws Exception {
        InputStream in = new java.io.FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[16384];
        int r;
        while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        out.close();
        in.close();
    }

    public static boolean isImage(String mime) {
        return mime != null && mime.startsWith("image/");
    }

    public static String guessMime(String url) {
        String e = extOf(url);
        switch (e) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "webp":
                return "image/webp";
            case "bmp":
                return "image/bmp";
            case "avif":
                return "image/avif";
            case "svg":
                return "image/svg+xml";
            case "mp4":
                return "video/mp4";
            case "webm":
                return "video/webm";
            case "mkv":
                return "video/x-matroska";
            case "mov":
                return "video/quicktime";
            case "m3u8":
                return "application/vnd.apple.mpegurl";
            case "mp3":
                return "audio/mpeg";
            case "m4a":
                return "audio/mp4";
            case "ogg":
                return "audio/ogg";
            case "wav":
                return "audio/wav";
            default:
                return "application/octet-stream";
        }
    }

    public static String extOf(String url) {
        if (url == null) return "bin";
        String path = Uri.parse(url).getLastPathSegment();
        if (path == null) path = "";
        int dot = path.lastIndexOf('.');
        if (dot < 0 || dot == path.length() - 1) return "bin";
        String e = path.substring(dot + 1).toLowerCase();
        if (e.length() > 5) return "bin";
        return e;
    }

    /** 支持双指缩放/拖动/双击放大的图片视图。 */
    static final class ZoomView extends View {
        private final Matrix matrix = new Matrix();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ScaleGestureDetector scaleDetector;
        private final GestureDetector gestureDetector;
        private Bitmap bitmap;
        private float baseScale = 1f;
        private float scale = 1f;
        private float tx, ty;
        private float lastX, lastY;
        private boolean dragging;

        ZoomView(Context c) {
            super(c);
            scaleDetector = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScale(ScaleGestureDetector d) {
                    float next = Math.max(baseScale * 0.9f, Math.min(baseScale * 5f, scale * d.getScaleFactor()));
                    zoomAt(next, d.getFocusX(), d.getFocusY());
                    return true;
                }
            });
            gestureDetector = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
                @Override
                public boolean onDoubleTap(MotionEvent e) {
                    zoomAt(scale > baseScale * 1.2f ? baseScale : baseScale * 2.4f, e.getX(), e.getY());
                    return true;
                }
            });
        }

        void setBitmap(Bitmap bm) {
            bitmap = bm;
            reset();
            invalidate();
        }

        private void reset() {
            if (bitmap == null || getWidth() == 0) return;
            baseScale = Math.min(1f * getWidth() / bitmap.getWidth(), 1f * getHeight() / bitmap.getHeight());
            scale = baseScale;
            tx = (getWidth() - bitmap.getWidth() * scale) / 2f;
            ty = (getHeight() - bitmap.getHeight() * scale) / 2f;
            clamp();
        }

        private void zoomAt(float next, float fx, float fy) {
            float ratio = next / scale;
            tx = fx - (fx - tx) * ratio;
            ty = fy - (fy - ty) * ratio;
            scale = next;
            clamp();
            invalidate();
        }

        private void clamp() {
            if (bitmap == null) return;
            float w = bitmap.getWidth() * scale;
            float h = bitmap.getHeight() * scale;
            if (w <= getWidth()) tx = (getWidth() - w) / 2f;
            else tx = Math.min(0, Math.max(getWidth() - w, tx));
            if (h <= getHeight()) ty = (getHeight() - h) / 2f;
            else ty = Math.min(0, Math.max(getHeight() - h, ty));
        }

        @Override
        protected void onDraw(Canvas cv) {
            if (bitmap == null) return;
            if (scale <= 0) reset();
            matrix.reset();
            matrix.postScale(scale, scale);
            matrix.postTranslate(tx, ty);
            cv.drawBitmap(bitmap, matrix, paint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            scaleDetector.onTouchEvent(ev);
            gestureDetector.onTouchEvent(ev);
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastX = ev.getX();
                    lastY = ev.getY();
                    dragging = true;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragging && !scaleDetector.isInProgress() && scale > baseScale * 1.01f) {
                        tx += ev.getX() - lastX;
                        ty += ev.getY() - lastY;
                        lastX = ev.getX();
                        lastY = ev.getY();
                        clamp();
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    return true;
                default:
                    return true;
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            reset();
        }
    }
}
