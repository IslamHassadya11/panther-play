package controller;

import android.os.Handler;
import android.os.Looper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import model.RoomMessages;

/**
 * One player's link to a room on the room server, as on the computer: it enters a room (a new one, one with a code,
 * or a quick match), reads what the room sends by asking again and again, and sends this player's messages. Every
 * answer of the room goes to the listener on the main thread. If the network breaks for a moment, it tries again.
 */
final class RoomClient {

    /** The room server of the game, the same one as on the computer. */
    static final String DEFAULT_SERVER = "https://pantherludolive.islamhassadya.com";
    /** The room server used: the game's own, or another one for a test ({@code -Dpantherludo.server=...}). */
    static final String SERVER = System.getProperty("pantherludo.server", DEFAULT_SERVER);

    /** No color wished. */
    static final int NO_COLOR = -1;

    private static final int CONNECT_MILLIS = 8_000;
    private static final int REQUEST_MILLIS = 12_000;
    /** How long the server holds a poll open, plus room for the network. */
    private static final int POLL_MILLIS = 20_000 + 12_000;
    private static final long RETRY_MILLIS = 1_200;

    private static final int OK = 200;
    private static final int BAD_REQUEST = 400;
    private static final int REFUSED = 409;
    private static final int GONE = 410;

    /** Told what the room sends, on the main thread. */
    interface Listener {
        void event(RoomMessages.Event event);

        void connection(boolean connected);

        void roomGone();
    }

    /** The room server refused to let the player in, with its reason. */
    static final class Refused extends Exception {
        private final String reason;

        Refused(String reason) {
            super("The room server refused: " + reason);
            this.reason = reason;
        }

        String reason() {
            return reason;
        }
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final String code;
    private final int seat;
    private final String token;
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private volatile boolean stopped;
    private Thread reader;

    private RoomClient(String code, int seat, String token) {
        this.code = code;
        this.seat = seat;
        this.token = token;
    }

    /** Opens a new room; this player is its host. Not on the main thread. */
    static RoomClient create(String name, int color) throws IOException, Refused {
        return enter("/create", RoomMessages.values("name", name, "color", colorText(color),
                "v", String.valueOf(RoomMessages.VERSION)));
    }

    /** Joins the room with this code. Not on the main thread. */
    static RoomClient join(String code, String name, int color) throws IOException, Refused {
        return enter("/join", RoomMessages.values("code", RoomMessages.tidyCode(code), "name", name,
                "color", colorText(color), "v", String.valueOf(RoomMessages.VERSION)));
    }

    /** Joins a quick match of this many players at this level. Not on the main thread. */
    static RoomClient match(String name, int size, String level, int color) throws IOException, Refused {
        return enter("/match", RoomMessages.values("name", name, "size", String.valueOf(size), "level", level,
                "color", colorText(color), "v", String.valueOf(RoomMessages.VERSION)));
    }

    private static String colorText(int color) {
        return color < 0 ? "" : String.valueOf(color);
    }

    private static RoomClient enter(String path, Map<String, String> request) throws IOException, Refused {
        Answer response = post(path, request, REQUEST_MILLIS);
        Map<String, String> answer;
        try {
            answer = RoomMessages.decode(response.body);
        } catch (IllegalArgumentException ex) {
            if (response.status == OK) {
                throw new IOException("Not a room server", ex);
            }
            answer = new LinkedHashMap<>();
        }
        if (response.status != OK) {
            throw new Refused(answer.getOrDefault("error", "unknown"));
        }
        if (!answer.containsKey("code")) {
            throw new IOException("Not a room server");
        }
        try {
            return new RoomClient(answer.get("code"), Integer.parseInt(answer.get("seat")), answer.get("token"));
        } catch (RuntimeException ex) {
            throw new IOException("The answer of the room server cannot be read", ex);
        }
    }

    /** @return the code of the room */
    String code() {
        return code;
    }

    /** @return this player's seat in the room; 0 is the host */
    int seat() {
        return seat;
    }

    /**
     * Starts reading what the room sends; every event, in its order, goes to the listener on the main thread.
     *
     * @param listener told the events
     */
    synchronized void listen(Listener listener) {
        if (reader != null) {
            return;
        }
        reader = new Thread(() -> read(listener), "room-reader");
        reader.setDaemon(true);
        reader.start();
    }

    private void read(Listener listener) {
        int next = 0;
        boolean connected = true;
        while (!stopped) {
            try {
                Answer response = post("/poll", RoomMessages.values("code", code, "token", token,
                        "from", String.valueOf(next)), POLL_MILLIS);
                if (stopped) {
                    return;
                }
                if (response.status == GONE) {
                    MAIN.post(listener::roomGone);
                    return;
                }
                if (response.status != OK) {
                    throw new IOException("Unexpected answer " + response.status);
                }
                List<RoomMessages.Event> events = RoomMessages.parseEvents(response.body);
                if (!connected) {
                    connected = true;
                    MAIN.post(() -> listener.connection(true));
                }
                for (RoomMessages.Event event : events) {
                    if (event.number() == next) {
                        next++;
                        MAIN.post(() -> listener.event(event));
                    }
                }
            } catch (IOException | IllegalArgumentException ex) {
                if (stopped) {
                    return;
                }
                if (connected) {
                    connected = false;
                    MAIN.post(() -> listener.connection(false));
                }
                pause();
            }
        }
    }

    /**
     * Sends a message of this player to the room, in the background, again and again until the room answers.
     *
     * @param kind   what kind of message
     * @param values its values
     */
    void send(String kind, Map<String, String> values) {
        if (stopped) {
            return;
        }
        Map<String, String> request = new LinkedHashMap<>(RoomMessages.values("code", code, "token", token,
                "kind", kind));
        request.putAll(values);
        sender.execute(() -> {
            while (!stopped) {
                try {
                    int status = post("/send", request, REQUEST_MILLIS).status;
                    if (status == OK || status == BAD_REQUEST || status == REFUSED || status == GONE) {
                        return;
                    }
                    pause();
                } catch (IOException ex) {
                    pause();
                }
            }
        });
    }

    /** Leaves the room: tells the room once, in the background, and stops reading. */
    void leave() {
        if (stopped) {
            return;
        }
        stopped = true;
        sender.shutdownNow();
        synchronized (this) {
            if (reader != null) {
                reader.interrupt();
            }
        }
        Thread goodbye = new Thread(() -> {
            try {
                post("/send", RoomMessages.values("code", code, "token", token, "kind", "leave"), 2_500);
            } catch (IOException ex) {
                // The server notices by itself that this player is gone.
            }
        }, "room-goodbye");
        goodbye.setDaemon(true);
        goodbye.start();
    }

    private void pause() {
        try {
            Thread.sleep(RETRY_MILLIS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            stopped = true;
        }
    }

    /** The status and the words of an answer of the room server. */
    private record Answer(int status, String body) {
    }

    private static Answer post(String path, Map<String, String> values, int timeout) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(SERVER + path).openConnection();
        try {
            connection.setConnectTimeout(CONNECT_MILLIS);
            connection.setReadTimeout(timeout);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
            connection.setRequestProperty("User-Agent", "PantherLudo/" + RoomMessages.VERSION);
            byte[] body = RoomMessages.encode(values).getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }
            int status = connection.getResponseCode();
            InputStream in = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            ByteArrayOutputStream text = new ByteArrayOutputStream();
            if (in != null) {
                try (InputStream stream = in) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = stream.read(buffer)) > 0) {
                        text.write(buffer, 0, read);
                    }
                }
            }
            return new Answer(status, text.toString(StandardCharsets.UTF_8.name()));
        } finally {
            connection.disconnect();
        }
    }
}
