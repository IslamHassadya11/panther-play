package nethttp;

import java.nio.charset.Charset;

/** Stands in for java.net.http.HttpResponse on Android. */
public final class HttpResponse<T> {
    private final int status;
    private final T body;
    private final HttpRequest request;

    HttpResponse(int status, T body, HttpRequest request) {
        this.status = status;
        this.body = body;
        this.request = request;
    }

    public int statusCode() {
        return status;
    }

    public T body() {
        return body;
    }

    public HttpRequest request() {
        return request;
    }

    /** Stands in for java.net.http.HttpResponse.BodyHandler on Android. */
    public interface BodyHandler<T> {
        T convert(byte[] bytes);
    }

    /** Stands in for java.net.http.HttpResponse.BodyHandlers on Android. */
    public static final class BodyHandlers {
        private BodyHandlers() {
        }

        public static BodyHandler<String> ofString() {
            return ofString(java.nio.charset.StandardCharsets.UTF_8);
        }

        public static BodyHandler<String> ofString(Charset charset) {
            return bytes -> new String(bytes, charset);
        }

        public static BodyHandler<byte[]> ofByteArray() {
            return bytes -> bytes;
        }

        public static BodyHandler<Void> discarding() {
            return bytes -> null;
        }
    }
}
