package quintino.finapp.expense.type.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ExpenseTypeRequest(
        @NotBlank
        @Size(max = 80, message = "deve ter no máximo {max} caracteres")
        String name,
        Long classificationId) {
}
