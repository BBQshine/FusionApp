package com.androlua.util;

import java.util.Date;
import java.util.Objects;

/* loaded from: classes.dex */
public class TimerX {
    private static long timerId;
    private final FinalizerHelper finalizer;
    private final TimerImpl impl;

    private static final class FinalizerHelper {
        private final TimerImpl impl;

        FinalizerHelper(TimerImpl timerImpl) {
            this.impl = timerImpl;
        }

        protected void finalize() {
            try {
                synchronized (this.impl) {
                    this.impl.finished = true;
                    this.impl.notify();
                }
            } finally {
                super.finalize();
            }
        }
    }

    private static final class TimerImpl extends Thread {
        private boolean cancelled;
        private boolean finished;
        private TimerHeap tasks = new TimerHeap();

        private static final class TimerHeap {
            private int DEFAULT_HEAP_SIZE;
            private int deletedCancelledNumber;
            private int size;
            private TimerTaskX[] timers;

            private TimerHeap() {
                this.DEFAULT_HEAP_SIZE = 256;
                this.timers = new TimerTaskX[256];
                this.size = 0;
                this.deletedCancelledNumber = 0;
            }

            private void downHeap(int i2) {
                int i3 = (i2 * 2) + 1;
                while (true) {
                    int i4 = this.size;
                    if (i3 >= i4 || i4 <= 0) {
                        return;
                    }
                    int i5 = i3 + 1;
                    if (i5 < i4) {
                        TimerTaskX[] timerTaskXArr = this.timers;
                        if (timerTaskXArr[i5].when < timerTaskXArr[i3].when) {
                            i3 = i5;
                        }
                    }
                    TimerTaskX[] timerTaskXArr2 = this.timers;
                    if (timerTaskXArr2[i2].when < timerTaskXArr2[i3].when) {
                        return;
                    }
                    TimerTaskX timerTaskX = timerTaskXArr2[i2];
                    timerTaskXArr2[i2] = timerTaskXArr2[i3];
                    timerTaskXArr2[i3] = timerTaskX;
                    int i6 = i3;
                    i3 = (i3 * 2) + 1;
                    i2 = i6;
                }
            }

            /* JADX INFO: Access modifiers changed from: private */
            public int getTask(TimerTaskX timerTaskX) {
                int i2 = 0;
                while (true) {
                    TimerTaskX[] timerTaskXArr = this.timers;
                    if (i2 >= timerTaskXArr.length) {
                        return -1;
                    }
                    if (timerTaskXArr[i2] == timerTaskX) {
                        return i2;
                    }
                    i2++;
                }
            }

            private void upHeap() {
                int i2 = this.size - 1;
                int i3 = (i2 - 1) / 2;
                while (true) {
                    TimerTaskX[] timerTaskXArr = this.timers;
                    if (timerTaskXArr[i2].when >= timerTaskXArr[i3].when) {
                        return;
                    }
                    TimerTaskX timerTaskX = timerTaskXArr[i2];
                    timerTaskXArr[i2] = timerTaskXArr[i3];
                    timerTaskXArr[i3] = timerTaskX;
                    int i4 = i3;
                    i3 = (i3 - 1) / 2;
                    i2 = i4;
                }
            }

            public void adjustMinimum() {
                downHeap(0);
            }

            public void delete(int i2) {
                int i3;
                if (i2 < 0 || i2 >= (i3 = this.size)) {
                    return;
                }
                TimerTaskX[] timerTaskXArr = this.timers;
                int i4 = i3 - 1;
                this.size = i4;
                timerTaskXArr[i2] = timerTaskXArr[i4];
                timerTaskXArr[i4] = null;
                downHeap(i2);
            }

            public void deleteIfCancelled() {
                int i2 = 0;
                while (i2 < this.size) {
                    if (this.timers[i2].cancelled) {
                        this.deletedCancelledNumber++;
                        delete(i2);
                        i2--;
                    }
                    i2++;
                }
            }

            public void insert(TimerTaskX timerTaskX) {
                TimerTaskX[] timerTaskXArr = this.timers;
                int length = timerTaskXArr.length;
                int i2 = this.size;
                if (length == i2) {
                    TimerTaskX[] timerTaskXArr2 = new TimerTaskX[i2 * 2];
                    System.arraycopy(timerTaskXArr, 0, timerTaskXArr2, 0, i2);
                    this.timers = timerTaskXArr2;
                }
                TimerTaskX[] timerTaskXArr3 = this.timers;
                int i3 = this.size;
                this.size = i3 + 1;
                timerTaskXArr3[i3] = timerTaskX;
                upHeap();
            }

            public boolean isEmpty() {
                return this.size == 0;
            }

            public TimerTaskX minimum() {
                return this.timers[0];
            }

            public void reset() {
                this.timers = new TimerTaskX[this.DEFAULT_HEAP_SIZE];
                this.size = 0;
            }
        }

        TimerImpl(String str, boolean z) {
            setName(str);
            setDaemon(z);
            start();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void insertTask(TimerTaskX timerTaskX) {
            this.tasks.insert(timerTaskX);
            notify();
        }

        public synchronized void cancel() {
            this.cancelled = true;
            this.tasks.reset();
            notify();
        }

        public int purge() {
            if (this.tasks.isEmpty()) {
                return 0;
            }
            this.tasks.deletedCancelledNumber = 0;
            this.tasks.deleteIfCancelled();
            return this.tasks.deletedCancelledNumber;
        }

        /* JADX WARN: Code restructure failed: missing block: B:46:0x0099, code lost:
        
            if (r2.isEnabled() == false) goto L101;
         */
        /* JADX WARN: Code restructure failed: missing block: B:48:0x009b, code lost:
        
            r2.run();
         */
        /* JADX WARN: Code restructure failed: missing block: B:52:0x00a0, code lost:
        
            r0 = move-exception;
         */
        /* JADX WARN: Code restructure failed: missing block: B:53:0x00a1, code lost:
        
            monitor-enter(r10);
         */
        /* JADX WARN: Code restructure failed: missing block: B:56:0x00a3, code lost:
        
            r10.cancelled = true;
         */
        /* JADX WARN: Code restructure failed: missing block: B:58:0x00a6, code lost:
        
            throw r0;
         */
        @Override // java.lang.Thread, java.lang.Runnable
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct add '--show-bad-code' argument
        */
        public void run() {
            /*
                r10 = this;
            L0:
                monitor-enter(r10)
                boolean r0 = r10.cancelled     // Catch: java.lang.Throwable -> Lb0
                if (r0 == 0) goto L7
                monitor-exit(r10)     // Catch: java.lang.Throwable -> Lb0
                return
            L7:
                com.androlua.util.TimerX$TimerImpl$TimerHeap r0 = r10.tasks     // Catch: java.lang.Throwable -> Lb0
                boolean r0 = r0.isEmpty()     // Catch: java.lang.Throwable -> Lb0
                if (r0 == 0) goto L1a
                boolean r0 = r10.finished     // Catch: java.lang.Throwable -> Lb0
                if (r0 == 0) goto L15
                monitor-exit(r10)     // Catch: java.lang.Throwable -> Lb0
                return
            L15:
                r10.wait()     // Catch: java.lang.InterruptedException -> L18 java.lang.Throwable -> Lb0
            L18:
                monitor-exit(r10)     // Catch: java.lang.Throwable -> Lb0
                goto L0
            L1a:
                long r0 = java.lang.System.currentTimeMillis()     // Catch: java.lang.Throwable -> Lb0
                com.androlua.util.TimerX$TimerImpl$TimerHeap r2 = r10.tasks     // Catch: java.lang.Throwable -> Lb0
                com.androlua.util.TimerTaskX r2 = r2.minimum()     // Catch: java.lang.Throwable -> Lb0
                java.lang.Object r3 = r2.lock     // Catch: java.lang.Throwable -> Lb0
                monitor-enter(r3)     // Catch: java.lang.Throwable -> Lb0
                boolean r4 = r2.cancelled     // Catch: java.lang.Throwable -> Lad
                r5 = 0
                if (r4 == 0) goto L34
                com.androlua.util.TimerX$TimerImpl$TimerHeap r0 = r10.tasks     // Catch: java.lang.Throwable -> Lad
                r0.delete(r5)     // Catch: java.lang.Throwable -> Lad
                monitor-exit(r3)     // Catch: java.lang.Throwable -> Lad
                monitor-exit(r10)     // Catch: java.lang.Throwable -> Lb0
                goto L0
            L34:
                long r6 = r2.when     // Catch: java.lang.Throwable -> Lad
                long r6 = r6 - r0
                monitor-exit(r3)     // Catch: java.lang.Throwable -> Lad
                r0 = 0
                int r3 = (r6 > r0 ? 1 : (r6 == r0 ? 0 : -1))
                if (r3 <= 0) goto L43
                r10.wait(r6)     // Catch: java.lang.InterruptedException -> L41 java.lang.Throwable -> Lb0
            L41:
                monitor-exit(r10)     // Catch: java.lang.Throwable -> Lb0
                goto L0
            L43:
                java.lang.Object r3 = r2.lock     // Catch: java.lang.Throwable -> Lb0
                monitor-enter(r3)     // Catch: java.lang.Throwable -> Lb0
                com.androlua.util.TimerX$TimerImpl$TimerHeap r4 = r10.tasks     // Catch: java.lang.Throwable -> Laa
                com.androlua.util.TimerTaskX r4 = r4.minimum()     // Catch: java.lang.Throwable -> Laa
                long r6 = r4.when     // Catch: java.lang.Throwable -> Laa
                long r8 = r2.when     // Catch: java.lang.Throwable -> Laa
                int r4 = (r6 > r8 ? 1 : (r6 == r8 ? 0 : -1))
                if (r4 == 0) goto L5a
                com.androlua.util.TimerX$TimerImpl$TimerHeap r4 = r10.tasks     // Catch: java.lang.Throwable -> Laa
                int r5 = com.androlua.util.TimerX.TimerImpl.TimerHeap.access$100(r4, r2)     // Catch: java.lang.Throwable -> Laa
            L5a:
                boolean r4 = r2.cancelled     // Catch: java.lang.Throwable -> Laa
                if (r4 == 0) goto L6a
                com.androlua.util.TimerX$TimerImpl$TimerHeap r0 = r10.tasks     // Catch: java.lang.Throwable -> Laa
                int r1 = com.androlua.util.TimerX.TimerImpl.TimerHeap.access$100(r0, r2)     // Catch: java.lang.Throwable -> Laa
                r0.delete(r1)     // Catch: java.lang.Throwable -> Laa
                monitor-exit(r3)     // Catch: java.lang.Throwable -> Laa
                monitor-exit(r10)     // Catch: java.lang.Throwable -> Lb0
                goto L0
            L6a:
                long r6 = r2.when     // Catch: java.lang.Throwable -> Laa
                r2.setScheduledTime(r6)     // Catch: java.lang.Throwable -> Laa
                com.androlua.util.TimerX$TimerImpl$TimerHeap r4 = r10.tasks     // Catch: java.lang.Throwable -> Laa
                r4.delete(r5)     // Catch: java.lang.Throwable -> Laa
                long r4 = r2.period     // Catch: java.lang.Throwable -> Laa
                int r6 = (r4 > r0 ? 1 : (r4 == r0 ? 0 : -1))
                if (r6 < 0) goto L91
                boolean r0 = r2.fixedRate     // Catch: java.lang.Throwable -> Laa
                if (r0 == 0) goto L84
                long r0 = r2.when     // Catch: java.lang.Throwable -> Laa
                long r0 = r0 + r4
                r2.when = r0     // Catch: java.lang.Throwable -> Laa
                goto L8d
            L84:
                long r0 = java.lang.System.currentTimeMillis()     // Catch: java.lang.Throwable -> Laa
                long r4 = r2.period     // Catch: java.lang.Throwable -> Laa
                long r0 = r0 + r4
                r2.when = r0     // Catch: java.lang.Throwable -> Laa
            L8d:
                r10.insertTask(r2)     // Catch: java.lang.Throwable -> Laa
                goto L93
            L91:
                r2.when = r0     // Catch: java.lang.Throwable -> Laa
            L93:
                monitor-exit(r3)     // Catch: java.lang.Throwable -> Laa
                monitor-exit(r10)     // Catch: java.lang.Throwable -> Lb0
                boolean r0 = r2.isEnabled()     // Catch: java.lang.Throwable -> La0
                if (r0 == 0) goto L0
                r2.run()     // Catch: java.lang.Throwable -> La0
                goto L0
            La0:
                r0 = move-exception
                monitor-enter(r10)
                r1 = 1
                r10.cancelled = r1     // Catch: java.lang.Throwable -> La7
                monitor-exit(r10)     // Catch: java.lang.Throwable -> La7
                throw r0
            La7:
                r0 = move-exception
                monitor-exit(r10)     // Catch: java.lang.Throwable -> La7
                throw r0
            Laa:
                r0 = move-exception
                monitor-exit(r3)     // Catch: java.lang.Throwable -> Laa
                throw r0     // Catch: java.lang.Throwable -> Lb0
            Lad:
                r0 = move-exception
                monitor-exit(r3)     // Catch: java.lang.Throwable -> Lad
                throw r0     // Catch: java.lang.Throwable -> Lb0
            Lb0:
                r0 = move-exception
                monitor-exit(r10)     // Catch: java.lang.Throwable -> Lb0
                throw r0
            */
            throw new UnsupportedOperationException("Method not decompiled: com.androlua.util.TimerX.TimerImpl.run():void");
        }
    }

    public TimerX(String str, boolean z) {
        Objects.requireNonNull(str, "name is null");
        TimerImpl timerImpl = new TimerImpl(str, z);
        this.impl = timerImpl;
        this.finalizer = new FinalizerHelper(timerImpl);
    }

    private static synchronized long nextId() {
        long j2;
        synchronized (TimerX.class) {
            j2 = timerId;
            timerId = 1 + j2;
        }
        return j2;
    }

    private void scheduleImpl(TimerTaskX timerTaskX, long j2, long j3, boolean z) {
        synchronized (this.impl) {
            if (this.impl.cancelled) {
                throw new IllegalStateException("Timer was canceled");
            }
            long currentTimeMillis = j2 + System.currentTimeMillis();
            if (currentTimeMillis < 0) {
                throw new IllegalArgumentException("Illegal delay to start the TimerTask: " + currentTimeMillis);
            }
            synchronized (timerTaskX.lock) {
                if (timerTaskX.isScheduled()) {
                    throw new IllegalStateException("TimerTask is scheduled already");
                }
                if (timerTaskX.cancelled) {
                    throw new IllegalStateException("TimerTask is canceled");
                }
                timerTaskX.when = currentTimeMillis;
                timerTaskX.period = j3;
                timerTaskX.fixedRate = z;
            }
            this.impl.insertTask(timerTaskX);
        }
    }

    public void cancel() {
        this.impl.cancel();
    }

    public int purge() {
        int purge;
        synchronized (this.impl) {
            purge = this.impl.purge();
        }
        return purge;
    }

    public void schedule(TimerTaskX timerTaskX, Date date) {
        if (date.getTime() < 0) {
            throw new IllegalArgumentException();
        }
        long time = date.getTime() - System.currentTimeMillis();
        scheduleImpl(timerTaskX, time < 0 ? 0L : time, -1L, false);
    }

    public void scheduleAtFixedRate(TimerTaskX timerTaskX, long j2, long j3) {
        if (j2 < 0 || j3 <= 0) {
            throw new IllegalArgumentException();
        }
        scheduleImpl(timerTaskX, j2, j3, true);
    }

    public void scheduleAtFixedRate(TimerTaskX timerTaskX, Date date, long j2) {
        if (j2 > 0 && date.getTime() >= 0) {
            scheduleImpl(timerTaskX, date.getTime() - System.currentTimeMillis(), j2, true);
            return;
        }
        throw new IllegalArgumentException();
    }

    public TimerX(String str) {
        this(str, false);
    }

    public void schedule(TimerTaskX timerTaskX, long j2) {
        if (j2 >= 0) {
            scheduleImpl(timerTaskX, j2, -1L, false);
            return;
        }
        throw new IllegalArgumentException();
    }

    public TimerX(boolean z) {
        this("Timer-" + nextId(), z);
    }

    public TimerX() {
        this(false);
    }

    public void schedule(TimerTaskX timerTaskX, long j2, long j3) {
        if (j2 >= 0 && j3 > 0) {
            scheduleImpl(timerTaskX, j2, j3, false);
            return;
        }
        throw new IllegalArgumentException();
    }

    public void schedule(TimerTaskX timerTaskX, Date date, long j2) {
        if (j2 > 0 && date.getTime() >= 0) {
            long time = date.getTime() - System.currentTimeMillis();
            scheduleImpl(timerTaskX, time < 0 ? 0L : time, j2, false);
            return;
        }
        throw new IllegalArgumentException();
    }
}
