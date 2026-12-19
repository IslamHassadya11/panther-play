package nethttp;

import java.net.URI;
import java.nio.charset.Charset;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Stands in for java.net.http.HttpRequest on Android. */
public final class HttpRequest {
    private final URI uri;
    private final String method;
    private final Map<String, String> headers;
    private final byte[] body;
    private final Duration timeout;

    private HttpRequest(Builder b) {
        uri = b.uri;
        method = b.method;
        headers = new LinkedHashMap<>(b.headers);
        body = b.body;
        timeout = b.timeout;
    }

    public static Builder newBuilder(URI uri) {
        return new Builder().uri(uri);
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public URI uri() {
        return uri;
    }

    public String method() {
        return method;
    }

    public Optional<Duration> timeout() {
        return Optional.ofNullable(timeout);
    }

    Map<String, String> headersMap() {
        return headers;
    }

    byte[] body() {
        return body;
    }

    /** Stands in for java.net.http.HttpRequest.BodyPublisher on Android. */
    public static final class BodyPublisher {
        final byte[] bytes;

        BodyPublisher(byte[] bytes) {
            this.bytes = bytes;
        }
    }

    /** Stands in for java.net.http.HttpRequest.BodyPublishers on Android. */
    public static final class BodyPublishers {
        private BodyPublishers() {
        }

        public static BodyPublisher ofString(String s) {
            return ofString(s, java.nio.charset.StandardCharsets.UTF_8);
        }

        public static BodyPublisher ofString(String s, Charset charset) {
            return new BodyPublisher(s.getBytes(charset));
        }

        public static BodyPublisher ofByteArray(byte[] buf) {
            return new BodyPublisher(buf.clone());
        }

        public static BodyPublisher noBody() {
            return new BodyPublisher(new byte[0]);
        }
    }

    /** Stands in for java.net.http.HttpRequest.Builder on Android. */
    public static final class Builder {
        private URI uri;
        private String method = "GET";
        private final Map<String, String> headers = new LinkedHashMap<>();
        private byte[] body;
        private Duration timeout;

        public Builder uri(URI uri) {
            this.uri = uri;
            return this;
        }

        public Builder header(String name, String value) {
            headers.put(name, value);
            return this;
        }

        public Builder setHeader(String name, String value) {
            headers.put(name, value);
            return this;
        }

        public Builder timeout(Duration duration) {
            timeout = duration;
            return this;
        }

        public Builder GET() {
            method = "GET";
            body = null;
            return this;
        }

        public Builder POST(BodyPublisher publisher) {
            method = "POST";
            body = publisher.bytes;
            return this;
        }

        public Builder PUT(BodyPublisher publisher) {
            method = "PUT";
            body = publisher.bytes;
            return this;
        }

        public Builder DELETE() {
            method = "DELETE";
            return this;
        }

        public HttpRequest build() {
            return new HttpRequest(this);
        }
    }
}
