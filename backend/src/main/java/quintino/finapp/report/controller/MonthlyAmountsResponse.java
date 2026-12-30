package quintino.finapp.report.controller;

import quintino.finapp.report.service.MonthlyAmounts;

import java.math.BigDecimal;
import java.util.List;

/** Always twelve amounts, from January to December. */
public record MonthlyAmountsResponse(List<BigDecimal> monthlyAmounts, BigDecimal total) {

    static MonthlyAmountsResponse from(MonthlyAmounts amounts) {
        return new MonthlyAmountsResponse(amounts.amounts(), amounts.total());
    }

}
