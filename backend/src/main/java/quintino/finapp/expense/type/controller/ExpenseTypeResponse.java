package quintino.finapp.expense.type.controller;

import quintino.finapp.expense.type.entity.ExpenseType;

public record ExpenseTypeResponse(Long id, String name, Long classificationId) {

    static ExpenseTypeResponse from(ExpenseType type) {
        return new ExpenseTypeResponse(type.getId(), type.getName(), type.getClassificationId());
    }

}
