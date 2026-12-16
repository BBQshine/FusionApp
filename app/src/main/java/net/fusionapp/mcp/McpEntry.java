package net.fusionapp.mcp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;

/** 供“我的”页面的列表项调用的入口。 */
public final class McpEntry {

    private McpEntry() {
    }

    public static void openFromMine(View view) {
        Context context = view.getContext();
        Intent intent = new Intent(context, McpSettingsActivity.class);
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
    }
}
