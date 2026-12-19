package sound;

/** Stands in for javax.sound.sampled.SourceDataLine on Android: sound written bit by bit to a streaming AudioTrack. */
public class SourceDataLine extends AbstractLine {
    private android.media.AudioTrack track;
    private int bufferSize;
    private long writtenFrames;
    private volatile boolean running;

    SourceDataLine(AudioFormat format) {
        this.format = format;
    }

    public void open(AudioFormat format) throws LineUnavailableException {
        open(format, -1);
    }

    public synchronized void open(AudioFormat format, int bufferSize) throws LineUnavailableException {
        if (open) {
            return;
        }
        this.format = format;
        int min = android.media.AudioTrack.getMinBufferSize(Math.round(format.getSampleRate()),
                format.androidChannels(), format.androidEncoding());
        if (min <= 0) {
            throw new LineUnavailableException("no sound");
        }
        int wanted = bufferSize > 0 ? bufferSize : Math.round(format.getSampleRate()) * format.getFrameSize() / 2;
        this.bufferSize = Math.max(min, wanted);
        try {
            track = format.track(android.media.AudioTrack.MODE_STREAM, this.bufferSize);
        } catch (RuntimeException e) {
            throw new LineUnavailableException(e.getMessage());
        }
        if (track.getState() != android.media.AudioTrack.STATE_INITIALIZED) {
            track.release();
            track = null;
            throw new LineUnavailableException("no sound");
        }
        gain.attach(track);
        writtenFrames = 0;
        open = true;
        fire(LineEvent.Type.OPEN);
    }

    public int write(byte[] b, int off, int len) {
        android.media.AudioTrack t;
        synchronized (this) {
            t = track;
        }
        if (t == null) {
            return 0;
        }
        byte[] out = format.forAndroid(b, off, len);
        int done = 0;
        while (done < out.length) {
            int n;
            try {
                n = t.write(out, done, out.length - done, android.media.AudioTrack.WRITE_BLOCKING);
            } catch (IllegalStateException e) {
                return done;
            }
            if (n <= 0) {
                break;
            }
            done += n;
        }
        writtenFrames += done / Math.max(1, format.getFrameSize());
        return done;
    }

    @Override
    public synchronized void start() {
        if (track != null && !running) {
            try {
                track.play();
                running = true;
                fire(LineEvent.Type.START);
            } catch (IllegalStateException ignored) {
                // Not playable.
            }
        }
    }

    @Override
    public void stop() {
        boolean was;
        synchronized (this) {
            was = running;
            running = false;
            if (track != null) {
                try {
                    track.pause();
                } catch (IllegalStateException ignored) {
                    // Already let go.
                }
            }
        }
        if (was) {
            fire(LineEvent.Type.STOP);
        }
    }

    @Override
    public void drain() {
        android.media.AudioTrack t = track;
        if (t == null || !running) {
            return;
        }
        long deadline = System.currentTimeMillis() + 5000;
        while (running && System.currentTimeMillis() < deadline) {
            try {
                if ((t.getPlaybackHeadPosition() & 0xFFFFFFFFL) >= writtenFrames) {
                    return;
                }
                Thread.sleep(10);
            } catch (IllegalStateException e) {
                return;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    @Override
    public synchronized void flush() {
        if (track != null) {
            try {
                track.flush();
            } catch (IllegalStateException ignored) {
                // Already let go.
            }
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
    public int getBufferSize() {
        return bufferSize;
    }

    @Override
    public int available() {
        return bufferSize;
    }

    @Override
    public synchronized long getLongFramePosition() {
        if (track == null) {
            return 0;
        }
        try {
            return track.getPlaybackHeadPosition() & 0xFFFFFFFFL;
        } catch (IllegalStateException e) {
            return 0;
        }
    }

    @Override
    public void close() {
        stop();
        android.media.AudioTrack t;
        synchronized (this) {
            t = track;
            track = null;
        }
        if (t != null) {
            try {
                t.flush();
            } catch (IllegalStateException ignored) {
                // Never started.
            }
            t.release();
        }
        if (open) {
            open = false;
            fire(LineEvent.Type.CLOSE);
        }
    }
}
