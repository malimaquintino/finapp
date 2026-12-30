package quintino.finapp.income.entry.service;

import java.math.BigDecimal;

/** Sum of the incomes of one type in one month, from 1 to 12. */
public record MonthlyIncomeTotal(Long incomeTypeId, int month, BigDecimal total) {
}
