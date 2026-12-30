package quintino.finapp.expense.entry.controller;

import quintino.finapp.expense.entry.entity.Expense;
import quintino.finapp.expense.entry.service.TypedExpense;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Only the listing carries the type name. */
public record ExpenseListItemResponse(Long id, Long typeId, String typeName, BigDecimal amount, LocalDate entryDate,
        String description) {

    static ExpenseListItemResponse from(TypedExpense typedExpense) {
        Expense expense = typedExpense.expense();
        return new ExpenseListItemResponse(expense.getId(), expense.getExpenseTypeId(), typedExpense.typeName(),
                expense.getAmount(), expense.getEntryDate(), expense.getDescription());
    }

}
