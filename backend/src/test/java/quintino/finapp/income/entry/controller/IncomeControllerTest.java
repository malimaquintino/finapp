package quintino.finapp.income.entry.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import quintino.finapp.income.entry.entity.Income;
import quintino.finapp.income.entry.service.IncomeService;
import quintino.finapp.income.entry.service.TypedIncome;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IncomeController.class)
class IncomeControllerTest {

    private static final String PATH = "/api/incomes";
    private static final BigDecimal AMOUNT = new BigDecimal("50.00");
    private static final LocalDate DATE = LocalDate.of(2026, 1, 10);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IncomeService service;

    @Test
    void shouldListPageWithTypeNames() throws Exception {
        when(service.findAll(2026, 1, 4L, 1, 5)).thenReturn(
                new PageImpl<>(List.of(new TypedIncome(income(), "Salário")), PageRequest.of(1, 5), 6));

        mockMvc.perform(get(PATH + "?year=2026&month=1&typeId=4&page=1&size=5"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "items": [{"id": 1, "typeId": 4, "typeName": "Salário", "amount": 50.00,
                                     "entryDate": "2026-01-10", "description": "Mensal"}],
                          "page": 1, "size": 5, "totalItems": 6, "totalPages": 2
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldListFirst20WhenNoParameterIsGiven() throws Exception {
        when(service.findAll(null, null, null, 0, 20)).thenReturn(Page.empty(PageRequest.of(0, 20)));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.size").value(20));
    }

    @ParameterizedTest
    @CsvSource({
            "month=1, informe o ano para filtrar por mês",
            "year=2026&month=13, deve ser menor que ou igual à 12",
            "year=2026&month=0, deve ser maior que ou igual à 1",
            "size=101, deve ser menor que ou igual à 100",
            "page=-1, deve ser maior que ou igual à 0",
            "year=abc, valor inválido"
    })
    void shouldReturn400WhenFilterIsInvalid(String query, String message) throws Exception {
        mockMvc.perform(get(PATH + "?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].message").value(message));
        verifyNoInteractions(service);
    }

    @Test
    void shouldFindById() throws Exception {
        when(service.findById(1L)).thenReturn(income());

        mockMvc.perform(get(PATH + "/1"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id": 1, "typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "description": "Mensal"}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn201WithListOnCreate() throws Exception {
        when(service.create(4L, AMOUNT, DATE, "Mensal", null)).thenReturn(List.of(income()));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {"typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "description": "Mensal"}"""))
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        [{"id": 1, "typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "description": "Mensal"}]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldAcceptCreationWithoutDateAndDescription() throws Exception {
        when(service.create(4L, AMOUNT, null, null, null)).thenReturn(List.of(income()));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("50.00")))
                .andExpect(status().isCreated());
        verify(service).create(4L, AMOUNT, null, null, null);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 60})
    void shouldAcceptRecurrenceWithinLimits(int count) throws Exception {
        when(service.create(4L, AMOUNT, null, null, count)).thenReturn(List.of(income(), income()));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(recurringBody(count)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1, 61})
    void shouldReturn400WhenRecurrenceIsOutOfLimits(int count) throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(recurringBody(count)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("recurrenceCount"));
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "10.005", "12345678901234", "null"})
    void shouldReturn400WhenAmountIsInvalid(String amount) throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body(amount)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("amount"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenTypeIsMissing() throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("{\"amount\": 50}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("typeId"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenDescriptionExceeds255Characters() throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"typeId\": 4, \"amount\": 50, \"description\": \"" + "a".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("deve ter no máximo 255 caracteres"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn422WhenTypeDoesNotExist() throws Exception {
        when(service.create(any(), any(), any(), any(), any())).thenThrow(new BusinessRuleException("Tipo inexistente."));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("50.00")))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Tipo inexistente."));
    }

    @Test
    void shouldReturn200OnUpdate() throws Exception {
        when(service.update(1L, 4L, AMOUNT, DATE, "Mensal")).thenReturn(income());

        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content("""
                        {"typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "description": "Mensal"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void shouldReturn400WhenUpdateHasNoDate() throws Exception {
        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content(body("50.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("entryDate"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn204OnDelete() throws Exception {
        mockMvc.perform(delete(PATH + "/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(service).delete(1L);
    }

    @Test
    void shouldReturn404WhenIdIsUnknown() throws Exception {
        when(service.findById(99L)).thenThrow(new ResourceNotFoundException("Não encontrado."));
        when(service.update(eq(99L), any(), any(), any(), any()))
                .thenThrow(new ResourceNotFoundException("Não encontrado."));
        doThrow(new ResourceNotFoundException("Não encontrado.")).when(service).delete(99L);

        mockMvc.perform(get(PATH + "/99")).andExpect(status().isNotFound());
        mockMvc.perform(put(PATH + "/99").contentType(MediaType.APPLICATION_JSON).content("""
                        {"typeId": 4, "amount": 50.00, "entryDate": "2026-01-10"}"""))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(PATH + "/99")).andExpect(status().isNotFound());
    }

    private static Income income() {
        Income income = new Income(4L, AMOUNT, DATE, "Mensal", Instant.parse("2026-01-10T12:00:00Z"));
        ReflectionTestUtils.setField(income, "id", 1L);
        return income;
    }

    private static String recurringBody(int count) {
        return "{\"typeId\": 4, \"amount\": 50.00, \"recurrenceCount\": " + count + "}";
    }

    private static String body(String amount) {
        return "{\"typeId\": 4, \"amount\": " + amount + "}";
    }

}
