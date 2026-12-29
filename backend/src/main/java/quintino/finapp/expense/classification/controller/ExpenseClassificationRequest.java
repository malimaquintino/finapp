package quintino.finapp.expense.classification.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ExpenseClassificationRequest(
        @NotBlank
        @Size(max = 60, message = "deve ter no máximo {max} caracteres")
        String name) {
}
