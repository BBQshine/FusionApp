package net.fusionapp.permission;

import io.github.rosemoe.sora.lang.EmptyLanguage;
import io.github.rosemoe.sora.lang.analysis.AnalyzeManager;

/** Minimal sora-editor language for the permission XML fragment. */
public final class XmlLanguage extends EmptyLanguage {

    private final XmlAnalyzeManager analyzeManager = new XmlAnalyzeManager();

    @Override
    public AnalyzeManager getAnalyzeManager() {
        return analyzeManager;
    }

    @Override
    public int getInterruptionLevel() {
        return INTERRUPTION_LEVEL_STRONG;
    }

    @Override
    public void destroy() {
    }
}
