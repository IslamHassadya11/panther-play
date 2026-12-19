package swing.event;

/** Stands in for javax.swing.event.DocumentEvent on Android. */
public interface DocumentEvent {
    int getOffset();

    int getLength();

    swing.text.Document getDocument();

    EventType getType();

    final class EventType {
        public static final EventType INSERT = new EventType("INSERT");
        public static final EventType REMOVE = new EventType("REMOVE");
        public static final EventType CHANGE = new EventType("CHANGE");
        private final String name;

        private EventType(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
