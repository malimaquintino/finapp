package quintino.finapp.report.controller;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.report.service.ReportService;
import quintino.finapp.shared.security.CurrentUserProvider;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
class ReportController {

    private final ReportService service;
    private final CurrentUserProvider currentUserProvider;

    ReportController(ReportService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/annual")
    AnnualReportResponse findAnnualReport(@Valid @ParameterObject AnnualReportFilterRequest filter) {
        return AnnualReportResponse.from(service.findAnnualReport(currentUserProvider.getUserId(), filter.year()));
    }

    @GetMapping("/years")
    List<Integer> findYears() {
        return service.findYears(currentUserProvider.getUserId());
    }

}
