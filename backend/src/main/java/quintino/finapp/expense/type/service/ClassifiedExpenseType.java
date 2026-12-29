package quintino.finapp.expense.type.service;

import quintino.finapp.expense.type.entity.ExpenseType;

/** An expense type with the name of its classification, or null when it has none. */
public record ClassifiedExpenseType(ExpenseType type, String classificationName) {
}
