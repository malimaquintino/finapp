package quintino.finapp.income.entry.controller;

import quintino.finapp.income.entry.entity.Income;
import quintino.finapp.income.entry.service.TypedIncome;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Only the listing carries the type name. */
public record IncomeListItemResponse(Long id, Long typeId, String typeName, BigDecimal amount, LocalDate entryDate,
        String description) {

    static IncomeListItemResponse from(TypedIncome typedIncome) {
        Income income = typedIncome.income();
        return new IncomeListItemResponse(income.getId(), income.getIncomeTypeId(), typedIncome.typeName(),
                income.getAmount(), income.getEntryDate(), income.getDescription());
    }

}
