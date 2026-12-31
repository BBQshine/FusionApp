package net.fusionapp.d.b;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Environment;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.appcompat.view.menu.MenuPopupHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import net.fusionapp.R;
import net.fusionapp.ui.e.p;
import net.fusionapp.ui.f.e.DeleteFileConfirmText;

import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * File browser bottom sheet, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.d.b.n and the n$b/n$c callbacks).
 *
 * <p>The delete confirmation now always uses the ordinary irreversible-delete
 * message (DeleteFileConfirmText.message), the "删除" button label, and no
 * arithmetic verification. That is the former PatchDeleteFileConfirm behavior:
 * its bytecode forced the verification-mode local to false.</p>
 *
 * <p>n$c stays a named inner class because the still-compiled package helpers
 * net.fusionapp.d.b.a/b/c take a net.fusionapp.d.b.n$c and call its public
 * b/d/f methods. n$c$a and n$b are represented by anonymous callbacks here.</p>
 */
public class n extends BottomSheetDialogFragment {

    private File d;
    private File e;
    private hange.litefileloader.f.d f;
    private TextView g;
    private FileFilter h;
    private ProgressBar i;
    private net.fusionapp.d.b.m j = new net.fusionapp.d.b.m();
    private d k;
    DialogInterface.OnKeyListener l = (dialog, keyCode, event) ->
            n.this.v(dialog, keyCode, event);
    private final FileFilter m = net.fusionapp.d.b.e.a;

    public static void A(n fragment, View view) {
        fragment.M(view);
    }

    private void B(p dialog, View view) {
        String name = dialog.L();
        int error = l(name);
        if (error != -1) {
            dialog.K().setError(requireActivity().getString(error));
            return;
        }
        String content = "";
        try {
            String extension = org.apache.commons.io.c.a(name);
            if (this.j.b(extension)) {
                content = this.j.a(name, extension);
            }
            String path = this.m().h().getAbsolutePath() + File.separatorChar + name;
            File file = new File(path);
            org.apache.commons.io.b.s(file, content);
            if (this.k != null) {
                this.k.c(file);
            }
            net.fusionapp.g.p.c(requireActivity(), R.string.message_create_success);
            dialog.dismiss();
            this.m().q();
        } catch (Exception error2) {
            if (!(error2 instanceof IOException)) {
                if (error2 instanceof RuntimeException) {
                    throw (RuntimeException) error2;
                }
                throw new RuntimeException(error2);
            }
            net.fusionapp.g.p.d(requireActivity(), error2.toString());
            error2.printStackTrace();
        }
    }

    private void D(p dialog, View view) {
        String name = dialog.L();
        int error = l(name);
        if (error != -1) {
            dialog.K().setError(requireActivity().getString(error));
            return;
        }
        File file = new File(this.m().h().getAbsolutePath() + File.separatorChar + name);
        if (file.mkdir()) {
            net.fusionapp.g.p.c(requireActivity(), R.string.message_create_success);
            dialog.dismiss();
            this.m().q();
        } else {
            net.fusionapp.g.p.c(requireActivity(), R.string.message_create_failed);
        }
    }

    public static void F(n fragment) {
        fragment.s();
    }

    public static n G(String rootDir, String targetDir) {
        n fragment = new n();
        Bundle args = new Bundle();
        args.putString("root_dir", rootDir);
        args.putString("target_dir", targetDir);
        fragment.setArguments(args);
        return fragment;
    }

    private void H(List<File> files, net.fusionapp.d.b.o.b callback) {
        N();
        net.fusionapp.d.b.o worker = new net.fusionapp.d.b.o((Context) requireActivity());
        worker.e(callback);
        worker.d(files);
    }

    private void K() {
        final p dialog = new p((Activity) requireActivity());
        dialog.H(R.string.title_create_new);
        dialog.R(R.string.action_file, null);
        dialog.B(R.string.action_folder, null);
        dialog.show();
        dialog.h().setOnClickListener(view -> C(dialog, view));
        dialog.f().setOnClickListener(view -> E(dialog, view));
    }

    @SuppressLint({"RestrictedApi"})
    private void M(View view) {
        MenuBuilder menu = new MenuBuilder(requireActivity());
        String[] labels = getResources().getStringArray(R.array.file_browser_menu);
        for (String label : labels) {
            menu.add(label);
        }
        menu.setCallback(new MenuBuilder.Callback() {
            @Override
            public boolean onMenuItemSelected(@NonNull MenuBuilder menuBuilder,
                                              @NonNull MenuItem item) {
                String title = item.getTitle().toString();
                if (title.equals(labels[0])) {
                    n.this.q().g().q();
                } else if (title.equals(labels[1])) {
                    n.this.K();
                } else if (title.equals(labels[2]) && n.this.n().f()) {
                    n.this.n().c();
                }
                return false;
            }

            @Override
            public void onMenuModeChange(@NonNull MenuBuilder menuBuilder) {
            }
        });
        new MenuPopupHelper(requireActivity(), menu, view).show();
    }

    private int l(String name) {
        if (name.length() == 0) {
            return R.string.message_input_is_empty;
        }
        if (name.contains(String.valueOf(File.separatorChar))) {
            return R.string.message_contains_unsupported_symbols;
        }
        File existing = new File(
                this.m().h().getAbsolutePath() + File.separatorChar + name);
        if (existing.exists()) {
            return R.string.error_file_already_exists;
        }
        return -1;
    }

    private void s() {
        hange.litefileloader.c loader = this.f.g();
        FileFilter filter = this.h;
        if (filter == null) {
            filter = this.m;
        }
        loader.f(filter);
        this.f.g().r(this.d);
        this.f.g().p(this.e);
        final String externalPath =
                Environment.getExternalStorageDirectory().getAbsolutePath();
        this.f.r(new hange.litefileloader.b() {
            @Override
            public void a(File file, List<hange.litefileloader.d> list) {
                String path = file.getAbsolutePath();
                if (path.contains(externalPath)) {
                    path = path.replace(externalPath, "");
                    if (path.isEmpty()) {
                        path = n.this.requireActivity().getString(R.string.external_storage);
                    }
                }
                n.this.g.setText(path);
            }

            @Override
            public void b() {
            }

            @Override
            public void e(File file) {
            }
        });
        this.f.t(new hange.litefileloader.f.g.f() {
            @Override
            public boolean a(RecyclerView.Adapter adapter, View view,
                             hange.litefileloader.d item, int position) {
                return u(adapter, view, item, position);
            }
        });
    }

    private boolean t(RecyclerView.Adapter<?> adapter, View view,
                      hange.litefileloader.d item, int position) {
        View nameView = view.findViewById(R.id.name);
        String name = item.b().getName();
        if (!"main.lua".equals(name)
                && !"control.json".equals(name)
                && !"view.json".equals(name)) {
            L(nameView, item);
        }
        return true;
    }

    private boolean v(DialogInterface dialog, int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK
                && event.getAction() == KeyEvent.ACTION_UP) {
            File current = this.f.g().h();
            File root = this.f.g().j();
            if (current.getAbsolutePath().equals(root.getAbsolutePath())) {
                return false;
            }
            this.f.g().c();
            return true;
        }
        return false;
    }

    public static boolean x(File file) {
        return true;
    }

    private void y(View view) {
        dismiss();
    }

    public void C(p dialog, View view) {
        B(dialog, view);
    }

    public void E(p dialog, View view) {
        D(dialog, view);
    }

    public void I(d listener) {
        this.k = listener;
    }

    public void J(FileFilter filter) {
        this.h = filter;
    }

    @SuppressLint({"RestrictedApi"})
    public void L(View view, hange.litefileloader.d item) {
        MenuBuilder menu = new MenuBuilder(requireActivity());
        String[] labels = getResources().getStringArray(
                R.array.file_browser_file_menu);
        for (String label : labels) {
            menu.add(label);
        }
        menu.setCallback(new c(item, labels));
        new MenuPopupHelper(requireActivity(), menu, view).show();
    }

    public void N() {
        this.i.setVisibility(View.VISIBLE);
    }

    public hange.litefileloader.c m() {
        return this.f.g();
    }

    public hange.litefileloader.f.g.d n() {
        return q().f();
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            this.d = new File(getArguments().getString("root_dir"));
            this.e = new File(getArguments().getString("target_dir"));
        }
    }

    @Override
    @Nullable
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_file_list_dialog, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        this.f = hange.litefileloader.f.d.q();
        getChildFragmentManager().beginTransaction()
                .replace(R.id.fragment_container_view, this.f).commit();
        hange.litefileloader.f.c.e().a(R.drawable.ic_view_compact_32,
                new String[]{"aly"});
        hange.litefileloader.f.c.e().a(R.drawable.ic_package,
                new String[]{"fap"});
        hange.litefileloader.f.c.e().a(R.drawable.ic_archive_module_24dp,
                new String[]{"fam"});
        this.g = view.findViewById(R.id.title);
        view.findViewById(R.id.dialog_close).setOnClickListener(clicked -> z(clicked));
        view.findViewById(R.id.dialog_menu).setOnClickListener(this::M);
        view.post(this::s);
        this.i = view.findViewById(R.id.progress_horizontal);
        Dialog dialog = getDialog();
        Objects.requireNonNull(dialog).setOnKeyListener(this.l);
    }

    public hange.litefileloader.f.d q() {
        return this.f;
    }

    public void r() {
        this.i.setVisibility(View.GONE);
    }

    public boolean u(RecyclerView.Adapter<?> adapter, View view,
                     hange.litefileloader.d item, int position) {
        return t(adapter, view, item, position);
    }

    public boolean w(DialogInterface dialog, int keyCode, KeyEvent event) {
        return v(dialog, keyCode, event);
    }

    public void z(View view) {
        y(view);
    }

    /**
     * File menu callback. Kept named c so existing package helpers can keep
     * taking net.fusionapp.d.b.n$c; their public b/d/f methods are provided.
     */
    final class c implements MenuBuilder.Callback {
        EditText d;
        TextInputLayout e;
        final hange.litefileloader.d f;
        final String[] g;

        c(hange.litefileloader.d item, String[] labels) {
            this.f = item;
            this.g = labels;
        }

        public void b(AlertDialog dialog, DialogInterface which) {
            net.fusionapp.g.v.f(requireContext(), dialog.getWindow(), this.d);
        }

        public void d(boolean verified, int expected, AlertDialog dialog,
                      File file, int position, View view) {
            EditText input = this.d;
            if (verified && input != null) {
                boolean correct = input.getText().toString()
                        .equals(String.valueOf(expected));
                if (!correct) {
                    this.e.setError(requireActivity().getString(
                            R.string.prompt_error_result));
                }
                verified = correct;
            } else {
                verified = true;
            }
            if (verified) {
                dialog.dismiss();
                n.this.H(net.fusionapp.data.a.e(file),
                        new net.fusionapp.d.b.o.b() {
                            @Override
                            public void a(List<File> deleted) {
                                n.this.r();
                                net.fusionapp.ui.e.n.a(n.this.requireActivity(), null,
                                        net.fusionapp.data.a.c(deleted));
                            }

                            @Override
                            public void b() {
                                n.this.r();
                                n.this.n().d().remove(position);
                                n.this.n().notifyItemRangeRemoved(position,
                                        n.this.n().getItemCount());
                                net.fusionapp.g.p.c(n.this.requireActivity(),
                                        R.string.message_remove_success);
                                if (n.this.k != null) {
                                    n.this.k.b(net.fusionapp.data.a.e(file));
                                }
                            }
                        });
            }
        }

        public void f(File file, p dialog, hange.litefileloader.d item,
                      int position, Dialog unused, String name) {
            File renamed = new File(
                    file.getParent() + File.separatorChar + name);
            if (renamed.exists()) {
                dialog.K().setError(requireActivity().getString(
                        R.string.error_file_already_exists));
                return;
            }
            if (file.renameTo(renamed)) {
                net.fusionapp.g.p.c(requireActivity(),
                        R.string.message_rename_success);
                item.e(renamed);
                n.this.n().notifyItemRangeChanged(position, 1);
                if (n.this.k != null) {
                    n.this.k.a(file, renamed);
                }
            } else {
                net.fusionapp.g.p.c(requireActivity(),
                        R.string.message_exec_failed);
            }
        }

        @Override
        public boolean onMenuItemSelected(@NonNull MenuBuilder menu,
                                          @NonNull MenuItem item) {
            String title = item.getTitle().toString();
            File file = this.f.b();
            int position = n.this.n().d().indexOf(this.f);
            if (title.equals(this.g[0])) {
                // The previous arithmetic "consciousness verification" was
                // disabled by PatchDeleteFileConfirm. Keep the branch shape
                // (used by the package helpers) but always take normal delete.
                boolean verified = false;
                int left = org.apache.commons.lang3.a.a(10, 100);
                int right = org.apache.commons.lang3.a.a(10, 100);
                MaterialAlertDialogBuilder builder =
                        new MaterialAlertDialogBuilder(n.this.requireActivity());
                builder.setTitle(R.string.title_confirm_delete);
                if (!verified) {
                    builder.setMessage(DeleteFileConfirmText.message(file));
                } else {
                    View verifyView = n.this.requireActivity().getLayoutInflater()
                            .inflate(R.layout.dialog_consciousness_verification,
                                    null, false);
                    builder.setView(verifyView);
                    this.e = verifyView.findViewById(R.id.text_input_layout);
                    this.e.setPrefixText(left + " + " + right + " =  ");
                    this.d = verifyView.findViewById(R.id.edit_text);
                }
                builder.setPositiveButton(R.string.delete, null);
                builder.setNegativeButton(android.R.string.cancel, null);
                AlertDialog dialog = builder.create();
                if (verified) {
                    dialog.setOnShowListener(which -> b(dialog, which));
                }
                dialog.show();
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(
                        clicked -> d(verified, left + right, dialog, file, position, clicked));
            } else if (title.equals(this.g[1])) {
                final p dialog = new p((Activity) n.this.requireActivity());
                dialog.G(title);
                dialog.T(file.getName());
                final hange.litefileloader.d fileItem = this.f;
                dialog.R(R.string.complete, (d, name) ->
                        this.f(file, dialog, fileItem, position, d, name));
                dialog.show();
            }
            return false;
        }

        @Override
        public void onMenuModeChange(@NonNull MenuBuilder menu) {
        }
    }

    public interface d {
        void a(File oldFile, File newFile);

        void b(List<File> files);

        void c(File file);
    }
}
