package net.fusionapp.editor.ui.activity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;

import net.fusionapp.R;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Dedicated image viewer opened from the code editor's project file tree.
 *
 * <p>The top bar shows the file name, modification time, size and pixel
 * dimensions. Its single right-hand button cycles the canvas through white,
 * black and gray; gray is the neutral backdrop for checking transparent PNGs
 * and WebP files. There is deliberately no overflow menu.</p>
 */
public final class ImageViewerActivity extends AppCompatActivity {

    private static final String EXTRA_PATH = "image_viewer_path";
    private static final String STATE_BACKGROUND = "image_viewer_background";
    private static final int BACKGROUND_WHITE = 0;
    private static final int BACKGROUND_BLACK = 1;
    private static final int BACKGROUND_GRAY = 2;
    private static final String[] BACKGROUND_NAMES = {"白色", "黑色", "灰色"};

    private int backgroundIndex = BACKGROUND_WHITE;
    private int[] backgroundColors;
    private View contentView;
    private ImageView imageView;
    private ProgressBar progressView;
    private TextView errorView;
    private ImageButton switchButton;

    /** Returns true for the raster image formats handled by the viewer. */
    public static boolean isImageFile(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return false;
        }
        switch (name.substring(dot + 1).toLowerCase(Locale.ROOT)) {
            case "png":
            case "jpg":
            case "jpeg":
            case "jpe":
            case "jfif":
            case "gif":
            case "webp":
            case "bmp":
            case "heic":
            case "heif":
                return true;
            default:
                return false;
        }
    }

    /** Opens the viewer for a file picked from the project file tree. */
    public static void open(Context context, File file) {
        if (context == null || file == null) {
            return;
        }
        Intent intent = new Intent(context, ImageViewerActivity.class);
        intent.putExtra(EXTRA_PATH, file.getAbsolutePath());
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String path = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PATH);
        File file = path == null ? null : new File(path);
        if (file == null || !file.isFile()) {
            Toast.makeText(this, "图片文件不存在", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if (savedInstanceState != null) {
            backgroundIndex = savedInstanceState.getInt(STATE_BACKGROUND, BACKGROUND_WHITE);
        }
        if (backgroundIndex < BACKGROUND_WHITE || backgroundIndex > BACKGROUND_GRAY) {
            backgroundIndex = BACKGROUND_WHITE;
        }
        backgroundColors = new int[]{
                ContextCompat.getColor(this, R.color.image_viewer_background_white),
                ContextCompat.getColor(this, R.color.image_viewer_background_black),
                ContextCompat.getColor(this, R.color.image_viewer_background_gray)
        };
        getWindow().setBackgroundDrawableResource(R.color.image_viewer_toolbar_bg);
        setContentView(R.layout.activity_image_viewer);

        contentView = findViewById(R.id.image_viewer_content);
        imageView = findViewById(R.id.image_viewer_image);
        progressView = findViewById(R.id.image_viewer_progress);
        errorView = findViewById(R.id.image_viewer_error);
        switchButton = findViewById(R.id.image_viewer_background);
        TextView titleView = findViewById(R.id.image_viewer_title);
        TextView subtitleView = findViewById(R.id.image_viewer_subtitle);

        titleView.setText(file.getName());
        subtitleView.setText(buildSubtitle(file));
        findViewById(R.id.image_viewer_back).setOnClickListener(view -> finish());
        switchButton.setOnClickListener(view -> {
            backgroundIndex = (backgroundIndex + 1) % backgroundColors.length;
            applyBackground();
        });
        applyBackground();
        loadImage(file);
    }

    private void loadImage(File file) {
        progressView.setVisibility(View.VISIBLE);
        errorView.setVisibility(View.GONE);
        Glide.with(this)
                .load(file)
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException error, Object model,
                                                Target<Drawable> target,
                                                boolean isFirstResource) {
                        progressView.setVisibility(View.GONE);
                        errorView.setVisibility(View.VISIBLE);
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(Drawable resource, Object model,
                                                   Target<Drawable> target,
                                                   DataSource dataSource,
                                                   boolean isFirstResource) {
                        progressView.setVisibility(View.GONE);
                        errorView.setVisibility(View.GONE);
                        return false;
                    }
                })
                .into(imageView);
    }

    private String buildSubtitle(File file) {
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(new Date(file.lastModified()));
        String subtitle = time + "  " + formatSize(file.length());
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try {
            BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        } catch (Throwable ignored) {
            // Keep the time and size even if the dimensions cannot be read.
        }
        if (options.outWidth > 0 && options.outHeight > 0) {
            subtitle += " (" + options.outWidth + "x" + options.outHeight + ")";
        }
        return subtitle;
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024L) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024.0) {
            return String.format(Locale.US, "%.2f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024.0) {
            return String.format(Locale.US, "%.2f MB", mb);
        }
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }

    private void applyBackground() {
        if (contentView == null || backgroundColors == null) {
            return;
        }
        int color = backgroundColors[backgroundIndex];
        contentView.setBackgroundColor(color);
        Window window = getWindow();
        window.setStatusBarColor(ContextCompat.getColor(this,
                R.color.image_viewer_toolbar_bg));
        window.setNavigationBarColor(color);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (backgroundIndex == BACKGROUND_WHITE) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        decor.setSystemUiVisibility(flags);
        if (switchButton != null) {
            switchButton.setContentDescription(
                    "切换背景（当前：" + BACKGROUND_NAMES[backgroundIndex] + "）");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (contentView != null) {
            // IdeEdgeToEdge paints the theme status/navigation bars in the
            // resume lifecycle callback after this method returns. Re-apply the
            // viewer's own gray/dark bars on the next main-thread message.
            contentView.post(this::applyBackground);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_BACKGROUND, backgroundIndex);
    }
}
