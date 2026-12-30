package quintino.finapp.income.entry.service;

import quintino.finapp.income.entry.entity.Income;

/** An income with the name of its type. */
public record TypedIncome(Income income, String typeName) {
}
