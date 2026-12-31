package net.fusionapp.project;

import android.content.Context;

import androidx.fragment.app.Fragment;

import net.fusionapp.R;

/**
 * Shared confirmations for pin/unpin and delete actions. The home card swipe
 * actions and the long-press menu both route through here so the wording and
 * destructive styling stay consistent.
 */
public final class ProjectDialogs {

    private ProjectDialogs() {
    }

    public static String label(g info) {
        if (info == null) {
            return "未命名工程";
        }
        String name = null;
        String version = null;
        try {
            if (info.b() != null) {
                name = info.b().getName();
                version = info.b().getVersionName();
            }
        } catch (Throwable ignored) {
        }
        if (name == null || name.trim().isEmpty()) {
            name = info.j() == null ? "未命名工程" : info.j().getName();
        }
        name = name.trim();
        version = version == null ? "" : version.trim();
        return version.isEmpty() ? name : name + " " + version;
    }

    public static void confirmTogglePin(Fragment fragment, g info) {
        if (fragment == null || info == null || info.j() == null) {
            return;
        }
        Context context = fragment.getContext();
        if (context == null) {
            return;
        }
        final String path = info.j().getAbsolutePath();
        final boolean pin = !ProjectPin.isPinned(context, path);
        String label = label(info);
        ConfirmDialog.show(context,
                pin ? "置顶项目？" : "取消置顶？",
                pin
                        ? "将「" + label + "」置顶到列表顶部"
                        : "将「" + label + "」取消置顶并恢复默认排序",
                pin ? "置顶" : "取消置顶",
                R.color.confirm_dialog_positive_blue,
                () -> ProjectPin.applyPinChange(fragment, context, path, pin));
    }

    public static void confirmDelete(Fragment fragment, g info, Runnable onConfirmed) {
        if (fragment == null || info == null) {
            return;
        }
        Context context = fragment.getContext();
        if (context == null) {
            return;
        }
        ConfirmDialog.show(context,
                "删除项目？",
                "「" + label(info) + "」将移到回收站，可在提示条中撤销，"
                        + "也可稍后在「设置 → 回收站」恢复或永久删除。",
                context.getString(R.string.delete),
                R.color.confirm_dialog_positive_red,
                onConfirmed);
    }
}
