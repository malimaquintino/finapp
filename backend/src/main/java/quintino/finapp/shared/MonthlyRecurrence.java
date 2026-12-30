package quintino.finapp.shared;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

/** Calculates the dates of an entry that repeats every month. */
public final class MonthlyRecurrence {

    public static final int MIN_COUNT = 2;
    public static final int MAX_COUNT = 60;

    private MonthlyRecurrence() {
    }

    /**
     * Returns one date per month, counting the start date. Each one is calculated from the start date, never from
     * the previous one, so January 31st gives February 28th and then March 31st.
     */
    public static List<LocalDate> datesFrom(LocalDate start, int count) {
        if (count < MIN_COUNT || count > MAX_COUNT) {
            throw new IllegalArgumentException(
                    "count must be between " + MIN_COUNT + " and " + MAX_COUNT + ", but was " + count);
        }
        return IntStream.range(0, count).mapToObj(start::plusMonths).toList();
    }

}
