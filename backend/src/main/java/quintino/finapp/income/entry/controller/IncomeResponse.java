package quintino.finapp.income.entry.controller;

import quintino.finapp.income.entry.entity.Income;

import java.math.BigDecimal;
import java.time.LocalDate;

public record IncomeResponse(Long id, Long typeId, BigDecimal amount, LocalDate entryDate, String description) {

    static IncomeResponse from(Income income) {
        return new IncomeResponse(income.getId(), income.getIncomeTypeId(), income.getAmount(),
                income.getEntryDate(), income.getDescription());
    }

}
