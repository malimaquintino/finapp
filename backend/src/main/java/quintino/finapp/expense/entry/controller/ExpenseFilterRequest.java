package quintino.finapp.expense.entry.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import quintino.finapp.shared.validation.MonthRequiresYear;
import quintino.finapp.shared.validation.YearMonthFilter;

/** Query parameters of the listing, all of them optional. */
@MonthRequiresYear
public record ExpenseFilterRequest(
        @Min(1) @Max(9999)
        Integer year,
        @Min(1) @Max(12)
        Integer month,
        Long typeId,
        @Min(0) @Max(1_000_000)
        Integer page,
        @Min(1) @Max(100)
        Integer size) implements YearMonthFilter {

    private static final int DEFAULT_SIZE = 20;

    public ExpenseFilterRequest {
        page = page == null ? 0 : page;
        size = size == null ? DEFAULT_SIZE : size;
    }

}
