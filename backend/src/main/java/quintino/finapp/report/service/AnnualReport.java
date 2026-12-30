package quintino.finapp.report.service;

import java.util.List;

/** Only types with at least one expense in the year have a row. The balance is incomes minus expenses. */
public record AnnualReport(int year, List<AnnualReportRow> rows, MonthlyAmounts incomeTotals,
        MonthlyAmounts expenseTotals, MonthlyAmounts balance) {
}
