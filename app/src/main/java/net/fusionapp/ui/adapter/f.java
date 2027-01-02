package net.fusionapp.ui.adapter;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.signature.ObjectKey;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;

import net.fusionapp.R;
import net.fusionapp.project.ProjectPin;
import net.fusionapp.project.g;
import net.fusionapp.ui.view.ProjectSwipeLayout;

import java.io.File;
import java.util.List;

/**
 * Project card adapter, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.ui.adapter.f). ProjectPin.decorateCard() is called directly, so
 * PatchProjectPin's adapter hook is no longer needed.
 */
public class f extends com.chad.library.a.a.b<g, BaseViewHolder> {

    /** Callbacks used by the swipe actions and the project card itself. */
    public interface Listener {
        void onProjectClick(int position, g project);

        void onProjectLongPress(View anchor, int position, g project);

        void onProjectPin(int position, g project, View actionView);

        void onProjectDelete(int position, g project, View actionView);
    }

    private Listener listener;

    public f(int layoutResource, List<g> list) {
        super(layoutResource, list);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    protected void m(BaseViewHolder holder, g item) {
        ImageView imageView = holder.findView(R.id.icon);
        if (imageView != null) {
            // 清单页更换 / 删除图标后 icon.png 会原地改写或删除，而 Glide 对 File 的默认缓存键只有路径，
            // 会把旧图标一直留在内存 / 磁盘缓存里。这里以「路径 + 修改时间 + 大小」作为签名，
            // 文件变化即换新键强制重新加载；图标不存在时直接显示默认图标，避免加载失败留空。
            File icon = item.d();
            if (icon != null && icon.exists()) {
                Glide.with(t())
                        .load(icon)
                        .signature(new ObjectKey(icon.getAbsolutePath() + ":"
                                + icon.lastModified() + ":" + icon.length()))
                        .diskCacheStrategy(DiskCacheStrategy.NONE)
                        .skipMemoryCache(true)
                        .placeholder(R.drawable.icon)
                        .error(R.drawable.icon)
                        .into(imageView);
            } else {
                Glide.with(t()).clear(imageView);
                imageView.setImageResource(R.drawable.icon);
            }
        }
        holder.setText(R.id.name,
                String.format("%s %s", item.b().getName(), item.b().getVersionName()));
        holder.setText(R.id.info, item.b().getPackageName());
        ProjectPin.decorateCard(holder.itemView.getContext(), holder.itemView, item);
        if (!(holder.itemView instanceof ProjectSwipeLayout)) {
            return;
        }
        ProjectSwipeLayout swipe = (ProjectSwipeLayout) holder.itemView;
        swipe.close(false);
        View card = holder.findView(R.id.project_card);
        if (card != null) {
            card.setOnClickListener(view -> {
                if (swipe.isOpen()) {
                    swipe.close(true);
                    return;
                }
                int position = holder.getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    ProjectSwipeLayout.closeCurrent(true);
                    listener.onProjectClick(position, item);
                }
            });
            card.setOnLongClickListener(view -> {
                if (swipe.isOpen()) {
                    swipe.close(true);
                    return true;
                }
                int position = holder.getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onProjectLongPress(view, position, item);
                    return true;
                }
                return false;
            });
        }
        final TextView pinAction = holder.findView(R.id.project_action_pin);
        if (pinAction != null) {
            boolean pinned = item.j() != null && ProjectPin.isPinned(
                    holder.itemView.getContext(), item.j().getAbsolutePath());
            pinAction.setText(pinned ? "取消置顶" : "置顶");
            pinAction.setOnClickListener(view -> {
                swipe.close(true);
                int position = holder.getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onProjectPin(position, item, view);
                }
            });
        }
        View deleteAction = holder.findView(R.id.project_action_delete);
        if (deleteAction != null) {
            deleteAction.setOnClickListener(view -> {
                swipe.close(true);
                int position = holder.getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onProjectDelete(position, item, view);
                }
            });
        }
    }

    @Override
    public BaseViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        return L(parent, viewType);
    }

    @Override
    public void onBindViewHolder(BaseViewHolder holder, int position) {
        // BaseQuickAdapter's raw binder delegates to I(holder, position); Java sees
        // the generic abstract overload separately, so state the delegation here.
        I(holder, position);
    }
}
