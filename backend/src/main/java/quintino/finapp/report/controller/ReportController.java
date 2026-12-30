package quintino.finapp.report.controller;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.report.service.ReportService;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
class ReportController {

    private final ReportService service;

    ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/annual")
    AnnualReportResponse findAnnualReport(@Valid @ParameterObject AnnualReportFilterRequest filter) {
        return AnnualReportResponse.from(service.findAnnualReport(filter.year()));
    }

    @GetMapping("/years")
    List<Integer> findYears() {
        return service.findYears();
    }

}
