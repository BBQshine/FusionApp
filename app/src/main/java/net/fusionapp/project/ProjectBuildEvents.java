package net.fusionapp.project;

/** Lightweight progress channel from packaging passes to the visible log sheet. */
public final class ProjectBuildEvents {

    public interface Sink {
        void onBuildEvent(String message);
    }

    private static volatile Sink sink;

    private ProjectBuildEvents() {
    }

    public static void setSink(Sink value) {
        sink = value;
    }

    public static void log(String message) {
        Sink current = sink;
        if (current != null && message != null && !message.isEmpty()) {
            current.onBuildEvent(message);
        }
    }

    public static void clearSink() {
        sink = null;
    }
}
