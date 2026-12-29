package net.fusionapp.ui.f.c;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import net.fusionapp.R;
import net.fusionapp.mcp.McpEntry;
import net.fusionapp.ui.fragment.manual.CodeManualActivity;
import net.fusionapp.ui.fragment.tools.CodeEditorActivity;
import net.fusionapp.ui.fragment.tools.DexRepositoryActivity;
import net.fusionapp.ui.fragment.tools.ProjectReplaceActivity;
import net.fusionapp.ui.fragment.tools.SourceBackupActivity;

/* compiled from: MarketFragment.java */
/* loaded from: classes2.dex */
public class a extends net.fusionapp.ui.f.a {
    @Override // net.fusionapp.ui.f.a
    public void g(View view) {
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(@NonNull LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        View view = layoutInflater.inflate(R.layout.fragment_dashboard, viewGroup, false);
        View manualCard = view.findViewById(R.id.tool_manual_card);
        if (manualCard != null) {
            manualCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(requireContext(), CodeManualActivity.class));
                }
            });
        }
        View replaceCard = view.findViewById(R.id.tool_project_replace_card);
        if (replaceCard != null) {
            replaceCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(requireContext(), ProjectReplaceActivity.class));
                }
            });
        }
        View dexRepoCard = view.findViewById(R.id.tool_dex_repo_card);
        if (dexRepoCard != null) {
            dexRepoCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(requireContext(), DexRepositoryActivity.class));
                }
            });
        }
        View codeEditorCard = view.findViewById(R.id.tool_code_editor_card);
        if (codeEditorCard != null) {
            codeEditorCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(requireContext(), CodeEditorActivity.class));
                }
            });
        }
        View sourceBackupCard = view.findViewById(R.id.tool_source_backup_card);
        if (sourceBackupCard != null) {
            sourceBackupCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(requireContext(), SourceBackupActivity.class));
                }
            });
        }
        View mcpCard = view.findViewById(R.id.tool_mcp_card);
        if (mcpCard != null) {
            mcpCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    McpEntry.openFromMine(v);
                }
            });
        }
        return view;
    }
}
