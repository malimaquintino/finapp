package quintino.finapp.expense.type.controller;

import quintino.finapp.expense.type.entity.ExpenseType;

/** Only the listing carries the classification name. */
public record ExpenseTypeListItemResponse(Long id, String name, Long classificationId, String classificationName) {

    static ExpenseTypeListItemResponse from(ExpenseType type, String classificationName) {
        return new ExpenseTypeListItemResponse(type.getId(), type.getName(), type.getClassificationId(),
                classificationName);
    }

}
