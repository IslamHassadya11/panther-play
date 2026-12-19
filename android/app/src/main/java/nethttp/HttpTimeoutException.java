package nethttp;

/** Stands in for java.net.http.HttpTimeoutException on Android. */
public class HttpTimeoutException extends java.io.IOException {
    public HttpTimeoutException(String message) {
        super(message);
    }
}
