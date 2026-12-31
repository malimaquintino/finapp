package quintino.finapp.expense.entry.controller;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import quintino.finapp.shared.MonthlyRecurrence;
import quintino.finapp.shared.validation.EntryDateRange;
import quintino.finapp.shared.validation.NoNullCharacter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Without entryDate, the expense is created today. Without recurrenceCount, only one is created. */
public record ExpenseCreateRequest(
        @NotNull
        Long typeId,
        @NotNull
        @Positive
        @Digits(integer = 13, fraction = 2, message = "deve ter no máximo {integer} dígitos inteiros e {fraction} casas decimais")
        BigDecimal amount,
        @EntryDateRange
        LocalDate entryDate,
        @Size(max = 255, message = "deve ter no máximo {max} caracteres")
        @NoNullCharacter
        String description,
        @Min(MonthlyRecurrence.MIN_COUNT)
        @Max(MonthlyRecurrence.MAX_COUNT)
        Integer recurrenceCount) {
}
