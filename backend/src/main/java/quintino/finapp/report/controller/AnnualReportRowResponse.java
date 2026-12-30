package quintino.finapp.report.controller;

import quintino.finapp.report.service.AnnualReportRow;

import java.math.BigDecimal;
import java.util.List;

public record AnnualReportRowResponse(Long typeId, String typeName, List<BigDecimal> monthlyAmounts,
        BigDecimal total) {

    static AnnualReportRowResponse from(AnnualReportRow row) {
        return new AnnualReportRowResponse(row.typeId(), row.typeName(), row.amounts().amounts(),
                row.amounts().total());
    }

}
