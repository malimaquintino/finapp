package quintino.finapp.expense.entry.service;

import quintino.finapp.expense.entry.entity.Expense;

/** An expense with the name of its type. */
public record TypedExpense(Expense expense, String typeName) {
}
