package quintino.finapp.expense.entry.service;

import java.math.BigDecimal;

/** Sum of the expenses of one type in one month, from 1 to 12. */
public record MonthlyExpenseTotal(Long expenseTypeId, int month, BigDecimal total) {
}
