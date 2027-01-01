package quintino.finapp.report.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import quintino.finapp.report.service.AnnualReport;
import quintino.finapp.report.service.AnnualReportRow;
import quintino.finapp.report.service.MonthlyAmounts;
import quintino.finapp.report.service.ReportService;
import quintino.finapp.shared.security.LoggedInMockMvcConfiguration;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static quintino.finapp.shared.security.LoggedInMockMvcConfiguration.USER_ID;

@WebMvcTest(ReportController.class)
@Import(LoggedInMockMvcConfiguration.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService service;

    @Test
    void shouldReturnAnnualReport() throws Exception {
        when(service.findAnnualReport(USER_ID, 2026)).thenReturn(report());

        mockMvc.perform(get("/api/reports/annual?year=2026"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "year": 2026,
                          "rows": [{"typeId": 9, "typeName": "Mercado",
                                    "monthlyAmounts": [2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2], "total": 24}],
                          "incomeTotals": {"monthlyAmounts": [1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1], "total": 12},
                          "expenseTotals": {"monthlyAmounts": [2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2], "total": 24},
                          "balance": {"monthlyAmounts": [-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1],
                                      "total": -12}
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldAcceptMissingYear() throws Exception {
        when(service.findAnnualReport(USER_ID, null)).thenReturn(report());

        mockMvc.perform(get("/api/reports/annual"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2026));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "0", "10000"})
    void shouldReturn400WhenYearIsInvalid(String year) throws Exception {
        mockMvc.perform(get("/api/reports/annual?year=" + year))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("year"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturnYears() throws Exception {
        when(service.findYears(USER_ID)).thenReturn(List.of(2027, 2026));

        mockMvc.perform(get("/api/reports/years"))
                .andExpect(status().isOk())
                .andExpect(content().json("[2027, 2026]", JsonCompareMode.STRICT));
    }

    private static AnnualReport report() {
        return new AnnualReport(2026, List.of(new AnnualReportRow(9L, "Mercado", amounts(2))), amounts(1),
                amounts(2), amounts(-1));
    }

    private static MonthlyAmounts amounts(int amount) {
        return new MonthlyAmounts(Collections.nCopies(12, BigDecimal.valueOf(amount)),
                BigDecimal.valueOf(amount * 12L));
    }

}
