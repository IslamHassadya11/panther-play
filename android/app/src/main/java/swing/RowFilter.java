package swing;

import java.util.regex.Pattern;

/** Stands in for javax.swing.RowFilter on Android. */
public abstract class RowFilter<M, I> {
    public enum ComparisonType { BEFORE, AFTER, EQUAL, NOT_EQUAL }

    /** Stands in for javax.swing.RowFilter.Entry on Android. */
    public abstract static class Entry<M, I> {
        public Entry() {
        }

        public abstract M getModel();

        public abstract int getValueCount();

        public abstract Object getValue(int index);

        public String getStringValue(int index) {
            Object value = getValue(index);
            return (value == null) ? "" : value.toString();
        }

        public abstract I getIdentifier();
    }

    public abstract boolean include(Entry<? extends M, ? extends I> entry);

    public static <M, I> RowFilter<M, I> regexFilter(String regex, int... indices) {
        Pattern pattern = Pattern.compile(regex);
        return new RowFilter<M, I>() {
            @Override
            public boolean include(Entry<? extends M, ? extends I> value) {
                if (indices.length == 0) {
                    for (int i = 0; i < value.getValueCount(); i++) {
                        if (pattern.matcher(value.getStringValue(i)).find()) {
                            return true;
                        }
                    }
                    return false;
                }
                for (int index : indices) {
                    if (pattern.matcher(value.getStringValue(index)).find()) {
                        return true;
                    }
                }
                return false;
            }
        };
    }

    public static <M, I> RowFilter<M, I> andFilter(Iterable<? extends RowFilter<? super M, ? super I>> filters) {
        return new RowFilter<M, I>() {
            @Override
            public boolean include(Entry<? extends M, ? extends I> value) {
                for (RowFilter<? super M, ? super I> filter : filters) {
                    if (!filter.include(value)) {
                        return false;
                    }
                }
                return true;
            }
        };
    }

    public static <M, I> RowFilter<M, I> orFilter(Iterable<? extends RowFilter<? super M, ? super I>> filters) {
        return new RowFilter<M, I>() {
            @Override
            public boolean include(Entry<? extends M, ? extends I> value) {
                for (RowFilter<? super M, ? super I> filter : filters) {
                    if (filter.include(value)) {
                        return true;
                    }
                }
                return false;
            }
        };
    }

    public static <M, I> RowFilter<M, I> notFilter(RowFilter<M, I> filter) {
        return new RowFilter<M, I>() {
            @Override
            public boolean include(Entry<? extends M, ? extends I> value) {
                return !filter.include(value);
            }
        };
    }
}
