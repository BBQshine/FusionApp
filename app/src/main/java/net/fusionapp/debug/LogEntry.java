package net.fusionapp.debug;

/** One line captured by the preview debug console. */
public final class LogEntry {

    static final String SOURCE_LUA = "LUA";
    static final String SOURCE_SYSTEM = "SYS";

    public final long time;
    public final String source;
    public final boolean error;
    public final String message;
    public final String runId;

    LogEntry(long time, String source, boolean error, String message, String runId) {
        this.time = time;
        this.source = source;
        this.error = error;
        this.message = message;
        this.runId = runId == null ? "" : runId;
    }
}
