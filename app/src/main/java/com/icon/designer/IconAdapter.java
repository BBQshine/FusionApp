package com.icon.designer;

import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 图标网格适配器，完全用代码构建 item 视图。 */
public class IconAdapter extends BaseAdapter {
    private final Context ctx;
    private List<IconEntry> data;
    private int tint = Color.BLACK;
    private int labelColor = Color.rgb(100, 100, 100);

    public IconAdapter(Context c, List<IconEntry> d) {
        ctx = c;
        data = d;
    }

    public void setData(List<IconEntry> d) {
        data = d;
        notifyDataSetChanged();
    }

    /** 追加数据（分页加载用）。拷贝成新列表，避免污染调用方传入的不可变列表 */
    public void appendData(List<IconEntry> more) {
        if (more == null || more.isEmpty()) return;
        List<IconEntry> merged = new ArrayList<IconEntry>(
                (data == null ? 0 : data.size()) + more.size());
        if (data != null) merged.addAll(data);
        merged.addAll(more);
        data = merged;
        notifyDataSetChanged();
    }

    /** 末尾追加但按「图标名 + 路径数」去重，防止分页边界重复 */
    public void appendDataDistinct(List<IconEntry> more) {
        if (more == null || more.isEmpty()) return;
        List<IconEntry> merged = new ArrayList<IconEntry>();
        Set<String> seen = new LinkedHashSet<String>();
        if (data != null) {
            for (IconEntry e : data) {
                merged.add(e);
                seen.add(sigOf(e));
            }
        }
        for (IconEntry e : more) {
            if (seen.add(sigOf(e))) merged.add(e);
        }
        data = merged;
        notifyDataSetChanged();
    }

    private static String sigOf(IconEntry e) {
        if (e == null) return "";
        return e.name + "|" + e.getPaths().size() + "|" + e.viewWidth();
    }

    public void setTint(int color) {
        tint = color;
        notifyDataSetChanged();
    }

    /** 图标名文字颜色（深色模式下需要浅色字） */
    public void setLabelColor(int color) {
        labelColor = color;
        notifyDataSetChanged();
    }

    @Override public int getCount() { return data == null ? 0 : data.size(); }

    @Override public Object getItem(int position) { return data.get(position); }

    @Override public long getItemId(int position) { return position; }

    @Override public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            LinearLayout box = new LinearLayout(ctx);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setPadding(dp(6), dp(10), dp(6), dp(10));

            IconView icon = new IconView(ctx);
            icon.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));

            TextView label = new TextView(ctx);
            label.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            label.setTextSize(10);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setPadding(0, dp(4), 0, 0);
            label.setTextColor(labelColor);

            box.addView(icon);
            box.addView(label);
            box.setTag(holder = new ViewHolder(icon, label));
            convertView = box;
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        IconEntry e = data.get(position);
        holder.icon.setIcon(e);
        holder.icon.setIconColor(tint);
        holder.label.setText(e.name);
        holder.label.setTextColor(labelColor);
        return convertView;
    }

    private int dp(float v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class ViewHolder {
        final IconView icon;
        final TextView label;

        ViewHolder(IconView i, TextView t) {
            icon = i;
            label = t;
        }
    }
}
