package quintino.finapp.expense.classification.controller;

import quintino.finapp.expense.classification.entity.ExpenseClassification;

public record ExpenseClassificationResponse(Long id, String name) {

    static ExpenseClassificationResponse from(ExpenseClassification classification) {
        return new ExpenseClassificationResponse(classification.getId(), classification.getName());
    }

}
