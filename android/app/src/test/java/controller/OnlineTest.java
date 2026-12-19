package controller;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.util.ArrayList;
import java.util.List;

import model.RoomMessages;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Plays the start of an online game against a room server given with {@code -Dpantherludo.server}: a host creates a
 * room, a friend joins it with its code, both see each other, the host starts the game and both get its start.
 * Without a server given, the test is left out.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class OnlineTest {

    private static void waitFor(java.util.function.BooleanSupplier done) throws InterruptedException {
        long until = System.currentTimeMillis() + 15_000;
        while (!done.getAsBoolean() && System.currentTimeMillis() < until) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(50);
        }
        ShadowLooper.idleMainLooper();
    }

    private static RoomClient.Listener into(List<RoomMessages.Event> events) {
        return new RoomClient.Listener() {
            @Override
            public void event(RoomMessages.Event event) {
                events.add(event);
            }

            @Override
            public void connection(boolean connected) {
            }

            @Override
            public void roomGone() {
            }
        };
    }

    @Test
    public void aFriendJoinsTheRoomAndTheGameStarts() throws Exception {
        Assume.assumeTrue("no room server given", System.getProperty("pantherludo.server") != null);
        RoomClient host = RoomClient.create("Islam", RoomClient.NO_COLOR);
        assertEquals(RoomMessages.CODE_LENGTH, host.code().length());
        assertEquals(0, host.seat());
        RoomClient friend = RoomClient.join(host.code().toLowerCase(), "Rami", RoomClient.NO_COLOR);
        assertEquals(1, friend.seat());
        List<RoomMessages.Event> seenByHost = new ArrayList<>();
        List<RoomMessages.Event> seenByFriend = new ArrayList<>();
        host.listen(into(seenByHost));
        friend.listen(into(seenByFriend));
        waitFor(() -> seenByHost.stream().filter(e -> e.type() == RoomMessages.Type.JOINED).count() == 2);
        assertEquals(2, seenByHost.stream().filter(e -> e.type() == RoomMessages.Type.JOINED).count());
        host.send("start", RoomMessages.values("questions", ""));
        waitFor(() -> seenByFriend.stream().anyMatch(e -> e.type() == RoomMessages.Type.START));
        assertTrue(seenByFriend.stream().anyMatch(e -> e.type() == RoomMessages.Type.START));
        // Both phones build the same match from the start of the room.
        RoomMessages.Event start = seenByFriend.stream().filter(e -> e.type() == RoomMessages.Type.START)
                .findFirst().orElseThrow();
        model.OnlineMatch one = new model.OnlineMatch(start);
        model.OnlineMatch two = new model.OnlineMatch(start);
        assertEquals(one.digest(), two.digest());
        assertEquals(2, one.game().players().size());
        host.leave();
        friend.leave();
    }
}
