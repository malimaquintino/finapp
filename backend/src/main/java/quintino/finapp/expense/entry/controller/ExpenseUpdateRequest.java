package quintino.finapp.expense.entry.controller;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Replaces every value, so entryDate is required: a missing date must not move the expense. */
public record ExpenseUpdateRequest(
        @NotNull
        Long typeId,
        @NotNull
        @Positive
        @Digits(integer = 13, fraction = 2, message = "deve ter no máximo {integer} dígitos inteiros e {fraction} casas decimais")
        BigDecimal amount,
        @NotNull
        LocalDate entryDate,
        @Size(max = 255, message = "deve ter no máximo {max} caracteres")
        String description) {
}
