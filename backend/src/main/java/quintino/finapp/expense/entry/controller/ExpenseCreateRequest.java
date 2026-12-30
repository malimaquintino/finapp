package quintino.finapp.expense.entry.controller;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Without entryDate, the expense is created today. */
public record ExpenseCreateRequest(
        @NotNull
        Long typeId,
        @NotNull
        @Positive
        @Digits(integer = 13, fraction = 2, message = "deve ter no máximo {integer} dígitos inteiros e {fraction} casas decimais")
        BigDecimal amount,
        LocalDate entryDate,
        @Size(max = 255, message = "deve ter no máximo {max} caracteres")
        String description) {
}
