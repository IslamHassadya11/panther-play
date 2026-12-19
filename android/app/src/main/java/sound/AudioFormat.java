package sound;

/** Stands in for javax.sound.sampled.AudioFormat on Android (16-bit PCM is what the game uses). */
public class AudioFormat {
    /** Stands in for javax.sound.sampled.AudioFormat.Encoding on Android. */
    public static class Encoding {
        public static final Encoding PCM_SIGNED = new Encoding("PCM_SIGNED");
        public static final Encoding PCM_UNSIGNED = new Encoding("PCM_UNSIGNED");
        public static final Encoding PCM_FLOAT = new Encoding("PCM_FLOAT");
        private final String name;

        public Encoding(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    protected Encoding encoding;
    protected float sampleRate;
    protected int sampleSizeInBits;
    protected int channels;
    protected int frameSize;
    protected float frameRate;
    protected boolean bigEndian;

    public AudioFormat(float sampleRate, int sampleSizeInBits, int channels, boolean signed, boolean bigEndian) {
        this(signed ? Encoding.PCM_SIGNED : Encoding.PCM_UNSIGNED, sampleRate, sampleSizeInBits, channels,
                (channels == -1 || sampleSizeInBits == -1) ? -1 : ((sampleSizeInBits + 7) / 8) * channels,
                sampleRate, bigEndian);
    }

    public AudioFormat(Encoding encoding, float sampleRate, int sampleSizeInBits, int channels, int frameSize,
                       float frameRate, boolean bigEndian) {
        this.encoding = encoding;
        this.sampleRate = sampleRate;
        this.sampleSizeInBits = sampleSizeInBits;
        this.channels = channels;
        this.frameSize = frameSize;
        this.frameRate = frameRate;
        this.bigEndian = bigEndian;
    }

    public Encoding getEncoding() {
        return encoding;
    }

    public float getSampleRate() {
        return sampleRate;
    }

    public int getSampleSizeInBits() {
        return sampleSizeInBits;
    }

    public int getChannels() {
        return channels;
    }

    public int getFrameSize() {
        return frameSize;
    }

    public float getFrameRate() {
        return frameRate;
    }

    public boolean isBigEndian() {
        return bigEndian;
    }

    /** The Android encoding for this format. */
    int androidEncoding() {
        if (encoding == Encoding.PCM_FLOAT) {
            return android.media.AudioFormat.ENCODING_PCM_FLOAT;
        }
        return sampleSizeInBits == 8 ? android.media.AudioFormat.ENCODING_PCM_8BIT
                : android.media.AudioFormat.ENCODING_PCM_16BIT;
    }

    int androidChannels() {
        return channels == 1 ? android.media.AudioFormat.CHANNEL_OUT_MONO : android.media.AudioFormat.CHANNEL_OUT_STEREO;
    }

    /** Turns big-endian or 8-bit unsigned data into what Android plays. */
    byte[] forAndroid(byte[] data, int offset, int length) {
        if (sampleSizeInBits == 16 && bigEndian) {
            byte[] out = new byte[length & ~1];
            for (int i = 0; i + 1 < length; i += 2) {
                out[i] = data[offset + i + 1];
                out[i + 1] = data[offset + i];
            }
            return out;
        }
        if (sampleSizeInBits == 8 && encoding == Encoding.PCM_SIGNED) {
            byte[] out = new byte[length];
            for (int i = 0; i < length; i++) {
                out[i] = (byte) (data[offset + i] + 128);
            }
            return out;
        }
        if (offset == 0 && length == data.length) {
            return data;
        }
        return java.util.Arrays.copyOfRange(data, offset, offset + length);
    }

    android.media.AudioTrack track(int mode, int bufferBytes) {
        android.media.AudioFormat f = new android.media.AudioFormat.Builder()
                .setSampleRate(Math.round(sampleRate))
                .setEncoding(androidEncoding())
                .setChannelMask(androidChannels())
                .build();
        android.media.AudioAttributes a = new android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_GAME)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        return new android.media.AudioTrack.Builder()
                .setAudioAttributes(a)
                .setAudioFormat(f)
                .setTransferMode(mode)
                .setBufferSizeInBytes(Math.max(bufferBytes, frameSize))
                .build();
    }

    @Override
    public String toString() {
        return encoding + " " + sampleRate + " Hz, " + sampleSizeInBits + " bit, " + channels + " channels";
    }
}
