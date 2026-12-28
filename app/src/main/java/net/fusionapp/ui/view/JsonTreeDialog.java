package net.fusionapp.ui.view;

import android.app.Activity;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import net.fusionapp.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Read-only collapsible tree view for the JSON document currently open in the
 * project code editor. Containers start collapsed below a fully expanded root;
 * tapping a container row toggles its children without touching the document.
 */
public final class JsonTreeDialog extends BottomSheetDialog {

    private static final int MAX_VALUE_CHARS = 280;

    private final Activity activity;
    private final Node rootNode;
    private final List<Node> rows = new ArrayList<>();
    private final RowAdapter adapter = new RowAdapter();
    private final int textPrimary;
    private final int textSecondary;
    private final int accent;

    private static final class Node {
        final String key;
        final Object value;
        boolean expanded;
        List<Node> children;
        int depth;

        Node(String key, Object value) {
            this.key = key;
            this.value = value;
        }

        boolean isContainer() {
            return value instanceof JSONObject || value instanceof JSONArray;
        }

        void ensureChildren() {
            if (children != null || !isContainer()) {
                return;
            }
            children = new ArrayList<>();
            if (value instanceof JSONObject) {
                JSONObject object = (JSONObject) value;
                Iterator<String> keys = object.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    children.add(new Node(key, object.opt(key)));
                }
            } else {
                JSONArray array = (JSONArray) value;
                for (int i = 0; i < array.length(); i++) {
                    children.add(new Node("[" + i + "]", array.opt(i)));
                }
            }
        }
    }

    /**
     * @throws JSONException when the editor text is not a complete JSON value
     */
    public JsonTreeDialog(Activity activity, String sourcePath, CharSequence jsonText)
            throws JSONException {
        super(activity);
        this.activity = activity;
        this.textPrimary = resolveColor(android.R.attr.textColorPrimary, 0xFF222222);
        this.textSecondary = resolveColor(android.R.attr.textColorSecondary, 0xFF777777);
        this.accent = ContextCompat.getColor(activity, R.color.colorAccent);

        String text = jsonText == null ? "" : jsonText.toString();
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        if (text.trim().isEmpty()) {
            throw new JSONException("JSON 内容为空");
        }
        JSONTokener tokener = new JSONTokener(text);
        Object parsed = tokener.nextValue();
        char extra = tokener.nextClean();
        if (extra != 0) {
            throw new JSONException("JSON 末尾存在多余内容：" + extra);
        }
        rootNode = new Node("$", parsed);
        rootNode.expanded = true;
        rebuildRows();

        View root = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_json_visualizer, null, false);
        int height = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.82f);
        ViewGroup.LayoutParams params = root.getLayoutParams();
        if (params != null) {
            params.height = height;
            root.setLayoutParams(params);
        } else {
            root.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, height));
        }
        TextView subtitle = (TextView) root.findViewById(R.id.json_viewer_subtitle);
        subtitle.setText(sourcePath == null ? "" : sourcePath);
        TextView info = (TextView) root.findViewById(R.id.json_viewer_info);
        String rootSummary = describeValue(parsed, true);
        info.setText(rootNode.isContainer()
                ? "根节点：" + rootSummary + " · 点击三角展开或收起"
                : "根节点：" + rootSummary);

        RecyclerView list = (RecyclerView) root.findViewById(R.id.json_viewer_list);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setAdapter(adapter);
        list.setItemAnimator(null);

        root.findViewById(R.id.json_viewer_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
        setContentView(root);
        setOnShowListener(dialog -> expandSheet());
    }

    private void expandSheet() {
        View sheet = findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (sheet != null) {
            BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(sheet);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        }
    }

    private void rebuildRows() {
        rows.clear();
        collect(rootNode, 0);
        adapter.notifyDataSetChanged();
    }

    private void collect(Node node, int depth) {
        node.depth = depth;
        rows.add(node);
        if (node.isContainer() && node.expanded) {
            node.ensureChildren();
            for (Node child : node.children) {
                collect(child, depth + 1);
            }
        }
    }

    private String describeValue(Object value, boolean root) {
        if (value == null || value == JSONObject.NULL) {
            return "null";
        }
        if (value instanceof JSONObject) {
            return "对象 · " + ((JSONObject) value).length() + " 个字段";
        }
        if (value instanceof JSONArray) {
            return "数组 · " + ((JSONArray) value).length() + " 项";
        }
        if (value instanceof String) {
            String quoted = JSONObject.quote((String) value);
            if (quoted.length() > MAX_VALUE_CHARS) {
                return quoted.substring(0, MAX_VALUE_CHARS - 2) + "…\"";
            }
            return quoted;
        }
        return String.valueOf(value);
    }

    private int dp(float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private int resolveColor(int attr, int fallback) {
        TypedValue value = new TypedValue();
        if (activity.getTheme().resolveAttribute(attr, value, true)) {
            if (value.resourceId != 0) {
                return ContextCompat.getColor(activity, value.resourceId);
            }
            return value.data;
        }
        return fallback;
    }

    private final class RowAdapter extends RecyclerView.Adapter<RowHolder> {
        @NonNull
        @Override
        public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new RowHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_json_visualizer_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull RowHolder holder, int position) {
            final Node node = rows.get(position);
            final boolean container = node.isContainer();
            int start = dp(8 + Math.min(node.depth, 18) * 18);
            holder.row.setPadding(start, holder.row.getPaddingTop(),
                    holder.row.getPaddingRight(), holder.row.getPaddingBottom());
            holder.arrow.setText(container ? (node.expanded ? "▾" : "▸") : "•");
            holder.arrow.setTextColor(container ? accent : textSecondary);
            holder.key.setText(node.key);
            holder.key.setTextColor(container ? accent : textPrimary);
            holder.value.setText(describeValue(node.value, false));
            holder.value.setTextColor(container ? accent : textSecondary);
            holder.row.setContentDescription(node.key + "："
                    + (container ? describeValue(node.value, false)
                    : describeValue(node.value, false)));
            if (container) {
                holder.row.setClickable(true);
                holder.row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        node.expanded = !node.expanded;
                        rebuildRows();
                    }
                });
            } else {
                holder.row.setOnClickListener(null);
                holder.row.setClickable(false);
            }
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }
    }

    private static final class RowHolder extends RecyclerView.ViewHolder {
        final LinearLayout row;
        final TextView arrow;
        final TextView key;
        final TextView value;

        RowHolder(View itemView) {
            super(itemView);
            row = (LinearLayout) itemView.findViewById(R.id.json_viewer_row);
            arrow = (TextView) itemView.findViewById(R.id.json_viewer_arrow);
            key = (TextView) itemView.findViewById(R.id.json_viewer_key);
            value = (TextView) itemView.findViewById(R.id.json_viewer_value);
        }
    }
}
