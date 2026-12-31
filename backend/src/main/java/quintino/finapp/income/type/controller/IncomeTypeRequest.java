package quintino.finapp.income.type.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import quintino.finapp.income.type.entity.IncomeNature;
import quintino.finapp.shared.validation.NoNullCharacter;

public record IncomeTypeRequest(
        @NotBlank
        @Size(max = 80, message = "deve ter no máximo {max} caracteres")
        @NoNullCharacter
        String name,
        IncomeNature nature) {
}
