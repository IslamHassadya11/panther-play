package sound;

import java.io.IOException;

/** Stands in for javax.sound.sampled.Clip on Android: a whole sound held in memory and played with AudioTrack. */
public class Clip extends AbstractLine {
    public static final int LOOP_CONTINUOUSLY = -1;
    private byte[] data;
    private int frames;
    private int startFrame;
    private android.media.AudioTrack track;
    private volatile boolean running;
    private int playId;

    Clip() {
    }

    public void open(AudioInputStream stream) throws LineUnavailableException, IOException {
        AudioFormat f = stream.getFormat();
        byte[] raw = stream.readRest();
        open(f, raw, 0, raw.length);
    }

    public void open(AudioFormat format, byte[] data, int offset, int bufferSize) throws LineUnavailableException {
        if (open) {
            throw new IllegalStateException("Clip is already open with format " + this.format);
        }
        this.format = format;
        this.data = format.forAndroid(data, offset, bufferSize);
        this.frames = this.data.length / Math.max(1, format.getFrameSize());
        open = true;
        fire(LineEvent.Type.OPEN);
    }

    public int getFrameLength() {
        return frames;
    }

    public long getMicrosecondLength() {
        return format == null ? 0 : (long) (frames * 1_000_000.0 / format.getFrameRate());
    }

    public synchronized void setFramePosition(int frames) {
        startFrame = Math.max(0, Math.min(this.frames, frames));
    }

    public void setMicrosecondPosition(long microseconds) {
        setFramePosition((int) (microseconds * format.getFrameRate() / 1_000_000.0));
    }

    public void loop(int count) {
        start();
    }

    @Override
    public synchronized void start() {
        if (!open || running || frames == 0) {
            return;
        }
        releaseTrack();
        try {
            int fs = format.getFrameSize();
            int from = startFrame * fs;
            int length = data.length - from;
            if (length <= 0) {
                return;
            }
            android.media.AudioTrack t = format.track(android.media.AudioTrack.MODE_STATIC, length);
            t.write(data, from, length);
            gain.attach(t);
            int id = ++playId;
            int count = length / fs;
            t.setNotificationMarkerPosition(Math.max(1, count - 1));
            t.setPlaybackPositionUpdateListener(new android.media.AudioTrack.OnPlaybackPositionUpdateListener() {
                @Override
                public void onMarkerReached(android.media.AudioTrack track) {
                    finished(id);
                }

                @Override
                public void onPeriodicNotification(android.media.AudioTrack track) {
                }
            }, Handlers.main());
            track = t;
            running = true;
            t.play();
            fire(LineEvent.Type.START);
            // A safety net if the marker never arrives.
            long millis = count * 1000L / Math.max(1, Math.round(format.getFrameRate())) + 400;
            Handlers.main().postDelayed(() -> finished(id), millis);
        } catch (RuntimeException e) {
            running = false;
            releaseTrack();
        }
    }

    private void finished(int id) {
        synchronized (this) {
            if (id != playId || !running) {
                return;
            }
            running = false;
            startFrame = frames;
            releaseTrack();
        }
        fire(LineEvent.Type.STOP);
    }

    @Override
    public void stop() {
        boolean was;
        synchronized (this) {
            was = running;
            running = false;
            playId++;
            if (track != null) {
                try {
                    startFrame = Math.min(frames, startFrame + track.getPlaybackHeadPosition());
                } catch (IllegalStateException ignored) {
                    // Already let go.
                }
            }
            releaseTrack();
        }
        if (was) {
            fire(LineEvent.Type.STOP);
        }
    }

    private void releaseTrack() {
        android.media.AudioTrack t = track;
        track = null;
        if (t != null) {
            try {
                t.pause();
                t.flush();
            } catch (IllegalStateException ignored) {
                // Never started.
            }
            t.release();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean isActive() {
        return running;
    }

    @Override
    public void drain() {
        while (running) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    @Override
    public void flush() {
    }

    @Override
    public int getBufferSize() {
        return data == null ? 0 : data.length;
    }

    @Override
    public int available() {
        return 0;
    }

    @Override
    public synchronized long getLongFramePosition() {
        if (track != null) {
            try {
                return startFrame + track.getPlaybackHeadPosition();
            } catch (IllegalStateException ignored) {
                return startFrame;
            }
        }
        return startFrame;
    }

    @Override
    public void close() {
        stop();
        if (open) {
            open = false;
            data = null;
            fire(LineEvent.Type.CLOSE);
        }
    }
}
