package quintino.finapp.report.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** Twelve amounts, from January to December, and their sum. */
public record MonthlyAmounts(List<BigDecimal> amounts, BigDecimal total) {

    private static final int MONTHS = 12;
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    /** The keys are the months, from 1 to 12. A missing month is worth zero. */
    static MonthlyAmounts of(Map<Integer, BigDecimal> amountsByMonth) {
        return of(IntStream.rangeClosed(1, MONTHS)
                .mapToObj(month -> amountsByMonth.getOrDefault(month, ZERO))
                .toList());
    }

    private static MonthlyAmounts of(List<BigDecimal> amounts) {
        return new MonthlyAmounts(amounts, amounts.stream().reduce(ZERO, BigDecimal::add));
    }

    MonthlyAmounts minus(MonthlyAmounts other) {
        return of(IntStream.range(0, MONTHS)
                .mapToObj(index -> amounts.get(index).subtract(other.amounts.get(index)))
                .toList());
    }

}
