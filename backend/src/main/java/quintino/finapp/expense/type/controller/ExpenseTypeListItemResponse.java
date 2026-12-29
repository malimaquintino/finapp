package quintino.finapp.expense.type.controller;

import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.service.ClassifiedExpenseType;

/** Only the listing carries the classification name. */
public record ExpenseTypeListItemResponse(Long id, String name, Long classificationId, String classificationName) {

    static ExpenseTypeListItemResponse from(ClassifiedExpenseType classifiedType) {
        ExpenseType type = classifiedType.type();
        return new ExpenseTypeListItemResponse(type.getId(), type.getName(), type.getClassificationId(),
                classifiedType.classificationName());
    }

}
