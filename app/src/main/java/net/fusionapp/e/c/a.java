package net.fusionapp.e.c;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import net.fusionapp.editor.bean.FileBean;
import net.fusionapp.editor.ui.fragment.x.ProjectPageStateBridge;
import net.fusionapp.project.g;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity-scoped editor tab model, restored from fusionapp-libs.jar.
 * The constructor seeds the project LiveData from the process-restore bridge.
 */
public class a extends ViewModel {

    private final MutableLiveData<String[]> a = new MutableLiveData<>();
    private final MutableLiveData<List<FileBean>> b =
            new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> c = new MutableLiveData<>();
    private final MutableLiveData<g> d = new MutableLiveData<>();

    public a() {
        this.d.setValue(ProjectPageStateBridge.takePendingProject());
    }

    public MutableLiveData<List<FileBean>> a() {
        return this.b;
    }

    public MutableLiveData<String[]> b() {
        return this.a;
    }

    public MutableLiveData<g> c() {
        return this.d;
    }

    public MutableLiveData<String> d() {
        return this.c;
    }

    public void e(String[] tabs) {
        this.a.setValue(tabs);
    }

    public void f(String path) {
        this.c.setValue(path);
    }

    public void g(g projectInfo) {
        this.d.setValue(projectInfo);
    }
}
