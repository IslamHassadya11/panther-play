package sound;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Stands in for javax.sound.sampled.AudioSystem on Android. */
public final class AudioSystem {
    public static final int NOT_SPECIFIED = -1;

    private AudioSystem() {
    }

    public static Clip getClip() throws LineUnavailableException {
        return new Clip();
    }

    public static SourceDataLine getSourceDataLine(AudioFormat format) throws LineUnavailableException {
        return new SourceDataLine(format);
    }

    public static Line getLine(Line.Info info) throws LineUnavailableException {
        if (info.getLineClass() == Clip.class) {
            return getClip();
        }
        if (info instanceof DataLine.Info d && d.getFormats().length > 0) {
            return new SourceDataLine(d.getFormats()[0]);
        }
        throw new IllegalArgumentException("No line matching " + info.getLineClass() + " is supported.");
    }

    public static boolean isLineSupported(Line.Info info) {
        return true;
    }

    public static AudioInputStream getAudioInputStream(File file) throws UnsupportedAudioFileException, IOException {
        try (InputStream in = new java.io.FileInputStream(file)) {
            return getAudioInputStream(new ByteArrayInputStream(in.readAllBytes()));
        }
    }

    /** Reads a WAV file: 8 or 16-bit PCM, or 32-bit float. */
    public static AudioInputStream getAudioInputStream(InputStream stream)
            throws UnsupportedAudioFileException, IOException {
        byte[] all = stream.readAllBytes();
        ByteBuffer b = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
        if (all.length < 12 || b.getInt(0) != 0x46464952 || b.getInt(8) != 0x45564157) {
            throw new UnsupportedAudioFileException("not a WAV file");
        }
        int at = 12;
        AudioFormat format = null;
        while (at + 8 <= all.length) {
            int id = b.getInt(at);
            int size = b.getInt(at + 4);
            int body = at + 8;
            if (id == 0x20746d66) {
                int tag = b.getShort(body) & 0xFFFF;
                int channels = b.getShort(body + 2);
                int rate = b.getInt(body + 4);
                int align = b.getShort(body + 12);
                int bits = b.getShort(body + 14);
                if (tag == 0xFFFE && size >= 40) {
                    tag = b.getShort(body + 24) & 0xFFFF;
                }
                if (tag == 3) {
                    format = new AudioFormat(AudioFormat.Encoding.PCM_FLOAT, rate, bits, channels, align, rate, false);
                } else if (tag == 1) {
                    format = new AudioFormat(bits == 8 ? AudioFormat.Encoding.PCM_UNSIGNED
                            : AudioFormat.Encoding.PCM_SIGNED, rate, bits, channels, align, rate, false);
                } else {
                    throw new UnsupportedAudioFileException("WAV encoding " + tag + " is not supported");
                }
            } else if (id == 0x61746164) {
                if (format == null) {
                    throw new UnsupportedAudioFileException("WAV data before its format");
                }
                int length = size < 0 || body + size > all.length ? all.length - body : size;
                return new AudioInputStream(new ByteArrayInputStream(all, body, length), format,
                        length / Math.max(1, format.getFrameSize()));
            }
            at = body + size + (size & 1);
        }
        throw new UnsupportedAudioFileException("WAV file without sound");
    }
}
