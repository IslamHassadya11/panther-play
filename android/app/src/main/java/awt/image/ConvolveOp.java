package awt.image;

import awt.RenderingHints;

/** Stands in for java.awt.image.ConvolveOp on Android (premultiplied colors, as Java does). */
public class ConvolveOp implements BufferedImageOp {
    public static final int EDGE_ZERO_FILL = 0;
    public static final int EDGE_NO_OP = 1;
    private final Kernel kernel;
    private final int edge;

    public ConvolveOp(Kernel kernel, int edgeCondition, RenderingHints hints) {
        this.kernel = kernel;
        this.edge = edgeCondition;
    }

    public ConvolveOp(Kernel kernel) {
        this(kernel, EDGE_ZERO_FILL, null);
    }

    public int getEdgeCondition() {
        return edge;
    }

    public final Kernel getKernel() {
        return (Kernel) kernel.clone();
    }

    @Override
    public final BufferedImage filter(BufferedImage src, BufferedImage dst) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (dst == null) {
            dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        }
        int[] in = src.getRGB(0, 0, w, h, null, 0, w);
        float[] a = new float[w * h], r = new float[w * h], g = new float[w * h], b = new float[w * h];
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            float al = (c >>> 24) / 255f;
            a[i] = c >>> 24;
            r[i] = ((c >> 16) & 0xff) * al;
            g[i] = ((c >> 8) & 0xff) * al;
            b[i] = (c & 0xff) * al;
        }
        int kw = kernel.getWidth(), kh = kernel.getHeight();
        float[] k = kernel.getKernelData(null);
        float[][] out;
        float[] row = separable(k, kw, kh);
        if (row != null) {
            float[] col = new float[kh];
            for (int y = 0; y < kh; y++) {
                col[y] = k[y * kw + firstNonZero(row)] / row[firstNonZero(row)];
            }
            out = new float[][]{pass(pass(a, w, h, row, true), w, h, col, false),
                    pass(pass(r, w, h, row, true), w, h, col, false), pass(pass(g, w, h, row, true), w, h, col, false),
                    pass(pass(b, w, h, row, true), w, h, col, false)};
        } else {
            out = new float[][]{full(a, w, h, k, kw, kh), full(r, w, h, k, kw, kh), full(g, w, h, k, kw, kh),
                    full(b, w, h, k, kw, kh)};
        }
        int x0 = kernel.getXOrigin(), y0 = kernel.getYOrigin();
        int[] res = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                boolean inside = x >= x0 && y >= y0 && x < w - (kw - 1 - x0) && y < h - (kh - 1 - y0);
                if (!inside) {
                    res[i] = edge == EDGE_NO_OP ? in[i] : 0;
                    continue;
                }
                int al = clamp(out[0][i]);
                if (al == 0) {
                    res[i] = 0;
                    continue;
                }
                float f = 255f / al;
                res[i] = (al << 24) | (clamp(out[1][i] * f) << 16) | (clamp(out[2][i] * f) << 8) | clamp(out[3][i] * f);
            }
        }
        dst.setRGB(0, 0, w, h, res, 0, w);
        return dst;
    }

    private static int firstNonZero(float[] v) {
        for (int i = 0; i < v.length; i++) {
            if (v[i] != 0) {
                return i;
            }
        }
        return 0;
    }

    /** The row of a kernel whose rows are all multiples of one row, or {@code null}. */
    private static float[] separable(float[] k, int kw, int kh) {
        int best = -1;
        float most = 0;
        for (int y = 0; y < kh; y++) {
            for (int x = 0; x < kw; x++) {
                if (Math.abs(k[y * kw + x]) > most) {
                    most = Math.abs(k[y * kw + x]);
                    best = y;
                }
            }
        }
        if (best < 0) {
            return null;
        }
        float[] row = new float[kw];
        System.arraycopy(k, best * kw, row, 0, kw);
        int pivot = firstNonZero(row);
        for (int y = 0; y < kh; y++) {
            float f = k[y * kw + pivot] / row[pivot];
            for (int x = 0; x < kw; x++) {
                if (Math.abs(k[y * kw + x] - row[x] * f) > 1e-6f) {
                    return null;
                }
            }
        }
        return row;
    }

    private static float[] pass(float[] src, int w, int h, float[] k, boolean horizontal) {
        float[] out = new float[src.length];
        int n = k.length;
        int origin = (n - 1) >> 1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float sum = 0;
                for (int i = 0; i < n; i++) {
                    // Java flips the kernel when it convolves.
                    int sx = horizontal ? x - origin + i : x;
                    int sy = horizontal ? y : y - origin + i;
                    if (sx < 0 || sy < 0 || sx >= w || sy >= h) {
                        continue;
                    }
                    sum += src[sy * w + sx] * k[n - 1 - i];
                }
                out[y * w + x] = sum;
            }
        }
        return out;
    }

    private static float[] full(float[] src, int w, int h, float[] k, int kw, int kh) {
        float[] out = new float[src.length];
        int ox = (kw - 1) >> 1, oy = (kh - 1) >> 1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float sum = 0;
                for (int j = 0; j < kh; j++) {
                    int sy = y - oy + j;
                    if (sy < 0 || sy >= h) {
                        continue;
                    }
                    for (int i = 0; i < kw; i++) {
                        int sx = x - ox + i;
                        if (sx < 0 || sx >= w) {
                            continue;
                        }
                        sum += src[sy * w + sx] * k[(kh - 1 - j) * kw + (kw - 1 - i)];
                    }
                }
                out[y * w + x] = sum;
            }
        }
        return out;
    }

    private static int clamp(float v) {
        return v <= 0 ? 0 : v >= 255 ? 255 : (int) (v + 0.5f);
    }
}
