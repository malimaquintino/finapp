package quintino.finapp.expense.entry.controller;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Query parameters of the listing, all of them optional. */
public record ExpenseFilterRequest(
        @Min(1) @Max(9999)
        Integer year,
        @Min(1) @Max(12)
        Integer month,
        Long typeId,
        @Min(0)
        Integer page,
        @Min(1) @Max(100)
        Integer size) {

    private static final int DEFAULT_SIZE = 20;

    public ExpenseFilterRequest {
        page = page == null ? 0 : page;
        size = size == null ? DEFAULT_SIZE : size;
    }

    @Schema(hidden = true)
    @AssertTrue(message = "informe o ano para filtrar por mês")
    public boolean isMonthWithYear() {
        return month == null || year != null;
    }

}
