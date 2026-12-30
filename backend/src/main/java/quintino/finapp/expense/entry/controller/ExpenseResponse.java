package quintino.finapp.expense.entry.controller;

import quintino.finapp.expense.entry.entity.Expense;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseResponse(Long id, Long typeId, BigDecimal amount, LocalDate entryDate, String description) {

    static ExpenseResponse from(Expense expense) {
        return new ExpenseResponse(expense.getId(), expense.getExpenseTypeId(), expense.getAmount(),
                expense.getEntryDate(), expense.getDescription());
    }

}
