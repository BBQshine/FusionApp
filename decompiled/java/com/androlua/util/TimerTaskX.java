package com.androlua.util;

/* loaded from: classes.dex */
public abstract class TimerTaskX implements Runnable {
    boolean cancelled;
    boolean fixedRate;
    final Object lock = new Object();
    private boolean mEnabled;
    long period;
    private long scheduledTime;
    long when;

    protected TimerTaskX() {
    }

    public boolean cancel() {
        boolean z;
        synchronized (this.lock) {
            z = !this.cancelled && this.when > 0;
            this.cancelled = true;
        }
        return z;
    }

    public long getPeriod() {
        return this.period;
    }

    long getWhen() {
        long j2;
        synchronized (this.lock) {
            j2 = this.when;
        }
        return j2;
    }

    public boolean isEnabled() {
        return this.mEnabled;
    }

    boolean isScheduled() {
        boolean z;
        synchronized (this.lock) {
            z = this.when > 0 || this.scheduledTime > 0;
        }
        return z;
    }

    @Override // java.lang.Runnable
    public abstract void run();

    public long scheduledExecutionTime() {
        long j2;
        synchronized (this.lock) {
            j2 = this.scheduledTime;
        }
        return j2;
    }

    public void setEnabled(boolean z) {
        this.mEnabled = z;
    }

    public void setPeriod(long j2) {
        this.period = j2;
    }

    public void setScheduledTime(long j2) {
        synchronized (this.lock) {
            this.scheduledTime = j2;
        }
    }
}
