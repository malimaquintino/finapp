package quintino.finapp.report.controller;

import quintino.finapp.report.service.AnnualReport;

import java.util.List;

public record AnnualReportResponse(int year, List<AnnualReportRowResponse> rows, MonthlyAmountsResponse incomeTotals,
        MonthlyAmountsResponse expenseTotals, MonthlyAmountsResponse balance) {

    static AnnualReportResponse from(AnnualReport report) {
        return new AnnualReportResponse(report.year(),
                report.rows().stream().map(AnnualReportRowResponse::from).toList(),
                MonthlyAmountsResponse.from(report.incomeTotals()),
                MonthlyAmountsResponse.from(report.expenseTotals()),
                MonthlyAmountsResponse.from(report.balance()));
    }

}
