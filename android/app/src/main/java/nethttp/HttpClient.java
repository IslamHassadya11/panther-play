package nethttp;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.time.Duration;
import java.util.Map;

/** Stands in for java.net.http.HttpClient on Android, with Android's HttpURLConnection. */
public class HttpClient {
    public enum Version { HTTP_1_1, HTTP_2 }

    public enum Redirect { NEVER, ALWAYS, NORMAL }

    private final Duration connectTimeout;

    private HttpClient(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public static HttpClient newHttpClient() {
        return new HttpClient(null);
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    /** Stands in for java.net.http.HttpClient.Builder on Android. */
    public static final class Builder {
        private Duration connectTimeout;

        public Builder version(Version version) {
            return this;
        }

        public Builder connectTimeout(Duration duration) {
            connectTimeout = duration;
            return this;
        }

        public Builder followRedirects(Redirect policy) {
            return this;
        }

        public Builder executor(java.util.concurrent.Executor executor) {
            return this;
        }

        public HttpClient build() {
            return new HttpClient(connectTimeout);
        }
    }

    public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler)
            throws IOException, InterruptedException {
        HttpURLConnection c = (HttpURLConnection) request.uri().toURL().openConnection();
        try {
            if (connectTimeout != null) {
                c.setConnectTimeout((int) connectTimeout.toMillis());
            }
            if (request.timeout().isPresent()) {
                c.setReadTimeout((int) request.timeout().get().toMillis());
            }
            c.setRequestMethod(request.method());
            for (Map.Entry<String, String> h : request.headersMap().entrySet()) {
                c.setRequestProperty(h.getKey(), h.getValue());
            }
            byte[] body = request.body();
            if (body != null) {
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(body.length);
                try (java.io.OutputStream out = c.getOutputStream()) {
                    out.write(body);
                }
            }
            int status = c.getResponseCode();
            InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
            byte[] bytes = in == null ? new byte[0] : in.readAllBytes();
            if (in != null) {
                in.close();
            }
            T value = handler.convert(bytes);
            return new HttpResponse<>(status, value, request);
        } catch (java.net.SocketTimeoutException e) {
            throw new HttpTimeoutException(e.getMessage());
        } finally {
            c.disconnect();
        }
    }
}
