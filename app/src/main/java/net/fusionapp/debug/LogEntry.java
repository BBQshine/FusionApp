package net.fusionapp.debug;

/** One line captured by the preview debug console. */
final class LogEntry {

    static final String SOURCE_LUA = "LUA";
    static final String SOURCE_SYSTEM = "SYS";

    final long time;
    final String source;
    final boolean error;
    final String message;

    LogEntry(long time, String source, boolean error, String message) {
        this.time = time;
        this.source = source;
        this.error = error;
        this.message = message;
    }
}
