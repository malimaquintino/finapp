package quintino.finapp.report.service;

/** The expenses of one type during the year. */
public record AnnualReportRow(Long typeId, String typeName, MonthlyAmounts amounts) {
}
