package net.fusionapp.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import net.fusionapp.R;
import net.fusionapp.project.g;
import net.fusionapp.project.ProjectPin;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Draws the home project list's section labels above the pinned and unpinned
 * groups. It only offsets/draws decoration space: adapter positions stay the
 * same, so click, long-press, swipe and pin handling keep using project indexes.
 */
public final class ProjectSectionDecoration extends RecyclerView.ItemDecoration {

    private final Context context;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int headerHeight;
    private final int leftInset;
    private final float baselineInset;
    private List<g> projects = Collections.emptyList();
    private int pinnedCount;
    private int totalCount;

    public ProjectSectionDecoration(Context context) {
        this.context = context;
        headerHeight = dp(34);
        leftInset = dp(12);
        baselineInset = dp(9);
        paint.setColor(ContextCompat.getColor(context, R.color.project_section_label));
        paint.setTextSize(sp(13));
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    /**
     * Refreshes the cached list and pinned count. Called after ProjectPin has
     * sorted the list and before the adapter is notified.
     */
    public void setProjects(List<g> list) {
        if (list == null || list.isEmpty()) {
            projects = Collections.emptyList();
            pinnedCount = 0;
            totalCount = 0;
            return;
        }
        projects = list;
        totalCount = list.size();
        List<String> pinnedPaths = ProjectPin.getPinned(context);
        if (pinnedPaths.isEmpty()) {
            pinnedCount = 0;
            return;
        }
        Set<String> pinned = new HashSet<>(pinnedPaths);
        int count = 0;
        for (g item : list) {
            if (item == null || item.j() == null) {
                continue;
            }
            File directory = item.j();
            if (pinned.contains(directory.getAbsolutePath())) {
                count++;
            }
        }
        pinnedCount = count;
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                               @NonNull RecyclerView parent,
                               @NonNull RecyclerView.State state) {
        int position = parent.getChildAdapterPosition(view);
        if (position == RecyclerView.NO_POSITION || totalCount <= 0) {
            return;
        }
        if (position == 0 && pinnedCount > 0) {
            outRect.top += headerHeight;
        } else if (position == pinnedCount && pinnedCount < totalCount) {
            outRect.top += headerHeight;
        }
    }

    @Override
    public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView parent,
                       @NonNull RecyclerView.State state) {
        if (totalCount <= 0) {
            return;
        }
        if (pinnedCount > 0) {
            drawHeader(canvas, parent, 0,
                    context.getString(R.string.project_section_pinned)
                            + " " + pinnedCount);
        }
        int unpinned = totalCount - pinnedCount;
        if (unpinned > 0) {
            drawHeader(canvas, parent, pinnedCount,
                    context.getString(R.string.project_section_all)
                            + " " + unpinned);
        }
    }

    private void drawHeader(Canvas canvas, RecyclerView parent, int adapterPosition,
                            String text) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (parent.getChildAdapterPosition(child) != adapterPosition) {
                continue;
            }
            float x = parent.getPaddingLeft() + leftInset;
            float baseline = child.getTop() - baselineInset;
            canvas.drawText(text, x, baseline, paint);
            return;
        }
    }

    private int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value,
                context.getResources().getDisplayMetrics());
    }
}
