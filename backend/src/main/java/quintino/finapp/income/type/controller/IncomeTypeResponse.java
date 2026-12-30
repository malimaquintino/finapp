package quintino.finapp.income.type.controller;

import quintino.finapp.income.type.entity.IncomeNature;
import quintino.finapp.income.type.entity.IncomeType;

public record IncomeTypeResponse(Long id, String name, IncomeNature nature) {

    static IncomeTypeResponse from(IncomeType type) {
        return new IncomeTypeResponse(type.getId(), type.getName(), type.getNature());
    }

}
