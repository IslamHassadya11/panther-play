package sound;

import java.io.IOException;
import java.io.InputStream;

/** Stands in for javax.sound.sampled.AudioInputStream on Android. */
public class AudioInputStream extends InputStream {
    private final InputStream stream;
    protected AudioFormat format;
    protected long frameLength;
    protected int frameSize;
    protected long framePos;

    public AudioInputStream(InputStream stream, AudioFormat format, long length) {
        this.stream = stream;
        this.format = format;
        this.frameLength = length;
        this.frameSize = Math.max(1, format.getFrameSize());
    }

    public AudioFormat getFormat() {
        return format;
    }

    public long getFrameLength() {
        return frameLength;
    }

    @Override
    public int read() throws IOException {
        if (frameSize != 1) {
            throw new IOException("cannot read a single byte if frame size > 1");
        }
        int b = stream.read();
        if (b >= 0) {
            framePos++;
        }
        return b;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        len -= len % frameSize;
        if (frameLength >= 0) {
            long left = (frameLength - framePos) * frameSize;
            if (left <= 0) {
                return -1;
            }
            len = (int) Math.min(len, left);
        }
        int n = stream.read(b, off, len);
        if (n > 0) {
            framePos += n / frameSize;
        }
        return n;
    }

    /** Reads everything left. */
    byte[] readRest() throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = read(buf, 0, buf.length)) > 0) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    @Override
    public int available() throws IOException {
        return stream.available();
    }

    @Override
    public void close() throws IOException {
        stream.close();
    }
}
