package quintino.finapp.report.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Without a year, the report is of the current one. */
public record AnnualReportFilterRequest(
        @Min(1) @Max(9999)
        Integer year) {
}
