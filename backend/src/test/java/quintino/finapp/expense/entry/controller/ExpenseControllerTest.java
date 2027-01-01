package quintino.finapp.expense.entry.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import quintino.finapp.expense.entry.entity.Expense;
import quintino.finapp.expense.entry.service.ExpenseService;
import quintino.finapp.expense.entry.service.TypedExpense;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ResourceNotFoundException;
import quintino.finapp.shared.security.LoggedInMockMvcConfiguration;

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
import static quintino.finapp.shared.security.LoggedInMockMvcConfiguration.USER_ID;

@WebMvcTest(ExpenseController.class)
@Import(LoggedInMockMvcConfiguration.class)
class ExpenseControllerTest {

    private static final String PATH = "/api/expenses";
    private static final BigDecimal AMOUNT = new BigDecimal("50.00");
    private static final LocalDate DATE = LocalDate.of(2026, 1, 10);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseService service;

    @Test
    void shouldListPageWithTypeNames() throws Exception {
        when(service.findAll(USER_ID, 2026, 1, 4L, 1, 5)).thenReturn(
                new PageImpl<>(List.of(new TypedExpense(expense(), "Água")), PageRequest.of(1, 5), 6));

        mockMvc.perform(get(PATH + "?year=2026&month=1&typeId=4&page=1&size=5"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "items": [{"id": 1, "typeId": 4, "typeName": "Água", "amount": 50.00,
                                     "entryDate": "2026-01-10", "description": "Conta"}],
                          "page": 1, "size": 5, "totalItems": 6, "totalPages": 2
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldListFirst20WhenNoParameterIsGiven() throws Exception {
        when(service.findAll(USER_ID, null, null, null, 0, 20)).thenReturn(Page.empty(PageRequest.of(0, 20)));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.size").value(20));
    }

    @ParameterizedTest
    @CsvSource({
            "month=1, month, informe o ano para filtrar por mês",
            "year=2026&month=13, month, deve ser menor que ou igual à 12",
            "year=2026&month=0, month, deve ser maior que ou igual à 1",
            "size=101, size, deve ser menor que ou igual à 100",
            "page=1000001, page, deve ser menor que ou igual à 1000000",
            "page=-1, page, deve ser maior que ou igual à 0",
            "year=abc, year, valor inválido"
    })
    void shouldReturn400WhenFilterIsInvalid(String query, String field, String message) throws Exception {
        mockMvc.perform(get(PATH + "?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].message").value(message));
        verifyNoInteractions(service);
    }

    @Test
    void shouldFindById() throws Exception {
        when(service.findById(USER_ID, 1L)).thenReturn(expense());

        mockMvc.perform(get(PATH + "/1"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id": 1, "typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "description": "Conta"}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn201WithListOnCreate() throws Exception {
        when(service.create(USER_ID, 4L, AMOUNT, DATE, "Conta", null)).thenReturn(List.of(expense()));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {"typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "description": "Conta"}"""))
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        [{"id": 1, "typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "description": "Conta"}]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldAcceptCreationWithoutDateAndDescription() throws Exception {
        when(service.create(USER_ID, 4L, AMOUNT, null, null, null)).thenReturn(List.of(expense()));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("50.00")))
                .andExpect(status().isCreated());
        verify(service).create(USER_ID, 4L, AMOUNT, null, null, null);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 60})
    void shouldAcceptRecurrenceWithinLimits(int count) throws Exception {
        when(service.create(USER_ID, 4L, AMOUNT, null, null, count)).thenReturn(List.of(expense(), expense()));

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

    @ParameterizedTest
    @ValueSource(strings = {"0026-05-10", "1999-12-31", "2101-01-01", "+12026-05-10"})
    void shouldReturn400WhenYearOfDateIsOutOfRange(String entryDate) throws Exception {
        String body = "{\"typeId\": 4, \"amount\": 50.00, \"entryDate\": \"" + entryDate + "\"}";

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("entryDate"))
                .andExpect(jsonPath("$.errors[0].message").value("deve ter o ano entre 2000 e 2100"));
        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("entryDate"));
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2000-01-01", "2100-12-31"})
    void shouldAcceptFirstAndLastDatesOfRange(String entryDate) throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"typeId\": 4, \"amount\": 50.00, \"entryDate\": \"" + entryDate + "\"}"))
                .andExpect(status().isCreated());
        verify(service).create(USER_ID, 4L, AMOUNT, LocalDate.parse(entryDate), null, null);
    }

    @Test
    void shouldReturn400WhenDescriptionHasNullCharacter() throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {"typeId": 4, "amount": 50.00, "description": "a\\u0000b"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("description"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldRejectRecurrenceCountOnUpdate() throws Exception {
        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content("""
                        {"typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "recurrenceCount": 3}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("recurrenceCount"));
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
        when(service.create(eq(USER_ID), any(), any(), any(), any(), any()))
                .thenThrow(new BusinessRuleException("Tipo inexistente."));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("50.00")))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Tipo inexistente."));
    }

    @Test
    void shouldReturn200OnUpdate() throws Exception {
        when(service.update(USER_ID, 1L, 4L, AMOUNT, DATE, "Conta")).thenReturn(expense());

        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content("""
                        {"typeId": 4, "amount": 50.00, "entryDate": "2026-01-10", "description": "Conta"}"""))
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
        verify(service).delete(USER_ID, 1L);
    }

    @Test
    void shouldReturn404WhenIdIsUnknown() throws Exception {
        when(service.findById(USER_ID, 99L)).thenThrow(new ResourceNotFoundException("Não encontrado."));
        when(service.update(eq(USER_ID), eq(99L), any(), any(), any(), any()))
                .thenThrow(new ResourceNotFoundException("Não encontrado."));
        doThrow(new ResourceNotFoundException("Não encontrado.")).when(service).delete(USER_ID, 99L);

        mockMvc.perform(get(PATH + "/99")).andExpect(status().isNotFound());
        mockMvc.perform(put(PATH + "/99").contentType(MediaType.APPLICATION_JSON).content("""
                        {"typeId": 4, "amount": 50.00, "entryDate": "2026-01-10"}"""))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(PATH + "/99")).andExpect(status().isNotFound());
    }

    private static Expense expense() {
        Expense expense = new Expense(USER_ID, 4L, AMOUNT, DATE, "Conta", Instant.parse("2026-01-10T12:00:00Z"));
        ReflectionTestUtils.setField(expense, "id", 1L);
        return expense;
    }

    private static String recurringBody(int count) {
        return "{\"typeId\": 4, \"amount\": 50.00, \"recurrenceCount\": " + count + "}";
    }

    private static String body(String amount) {
        return "{\"typeId\": 4, \"amount\": " + amount + "}";
    }

}
