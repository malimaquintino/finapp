package quintino.finapp.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.http.HttpResponse;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import quintino.finapp.BrowserSession;
import quintino.finapp.TestcontainersConfiguration;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Ana has one record of each kind and Bruno has none. Bruno tries to reach the records of Ana in every endpoint.
 * All the requests are real, with the session of each one.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class UserIsolationTest {

    private static final String CLASSIFICATIONS = "/api/expense-classifications";
    private static final String EXPENSE_TYPES = "/api/expense-types";
    private static final String INCOME_TYPES = "/api/income-types";
    private static final String EXPENSES = "/api/expenses";
    private static final String INCOMES = "/api/incomes";
    private static final long UNKNOWN_ID = 999_999;

    private final JsonMapper json = new JsonMapper();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    private BrowserSession ana;
    private BrowserSession bruno;
    private long classificationId;
    private long expenseTypeId;
    private long incomeTypeId;
    private long expenseId;
    private long incomeId;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("truncate app_user cascade");
        ana = loggedIn("Ana", "ana@example.com");
        bruno = loggedIn("Bruno", "bruno@example.com");
        classificationId = create(ana, CLASSIFICATIONS, "{\"name\": \"Fixo\"}").get("id").asLong();
        expenseTypeId = create(ana, EXPENSE_TYPES, type("Mercado", classificationId)).get("id").asLong();
        incomeTypeId = create(ana, INCOME_TYPES, "{\"name\": \"Mercado\"}").get("id").asLong();
        expenseId = create(ana, EXPENSES, entry(expenseTypeId)).get(0).get("id").asLong();
        incomeId = create(ana, INCOMES, entry(incomeTypeId)).get(0).get("id").asLong();
    }

    @Test
    void shouldListOnlyOwnRecords() throws Exception {
        for (String path : new String[] {CLASSIFICATIONS, EXPENSE_TYPES, INCOME_TYPES}) {
            assertThat(read(bruno, path)).as(path).isEmpty();
            assertThat(read(ana, path)).as(path).hasSize(1);
        }
        for (String path : new String[] {EXPENSES, INCOMES}) {
            assertThat(read(bruno, path).get("items")).as(path).isEmpty();
            assertThat(read(bruno, path).get("totalItems").asInt()).as(path).isZero();
            assertThat(read(ana, path).get("items")).as(path).hasSize(1);
        }
    }

    @Test
    void shouldFindNothingWhenFilteringByTypeOfAnotherUser() throws Exception {
        assertThat(read(bruno, EXPENSES + "?typeId=" + expenseTypeId).get("items")).isEmpty();
        assertThat(read(bruno, INCOMES + "?typeId=" + incomeTypeId).get("items")).isEmpty();
        assertThat(read(ana, EXPENSES + "?typeId=" + expenseTypeId).get("items")).hasSize(1);
        assertThat(read(ana, INCOMES + "?typeId=" + incomeTypeId).get("items")).hasSize(1);
    }

    @Test
    void shouldAnswerGetAsIfRecordOfAnotherUserDidNotExist() throws Exception {
        assertSameAsUnknown(bruno.get(EXPENSES + "/" + expenseId), bruno.get(EXPENSES + "/" + UNKNOWN_ID), 404);
        assertSameAsUnknown(bruno.get(INCOMES + "/" + incomeId), bruno.get(INCOMES + "/" + UNKNOWN_ID), 404);
    }

    @Test
    void shouldAnswerDeleteAsIfRecordOfAnotherUserDidNotExist() throws Exception {
        String before = everythingOfAna();

        assertSameAsUnknown(bruno.delete(EXPENSES + "/" + expenseId), bruno.delete(EXPENSES + "/" + UNKNOWN_ID), 404);
        assertSameAsUnknown(bruno.delete(INCOMES + "/" + incomeId), bruno.delete(INCOMES + "/" + UNKNOWN_ID), 404);

        assertThat(everythingOfAna()).isEqualTo(before);
    }

    @Test
    void shouldAnswerUpdateAsIfRecordOfAnotherUserDidNotExist() throws Exception {
        long ownExpenseType = create(bruno, EXPENSE_TYPES, type("Luz", null)).get("id").asLong();
        long ownIncomeType = create(bruno, INCOME_TYPES, "{\"name\": \"Bônus\"}").get("id").asLong();
        String before = everythingOfAna();

        assertUpdateNotFound(CLASSIFICATIONS, classificationId, "{\"name\": \"Alterado\"}");
        assertUpdateNotFound(EXPENSE_TYPES, expenseTypeId, type("Alterado", null));
        assertUpdateNotFound(INCOME_TYPES, incomeTypeId, "{\"name\": \"Alterado\"}");
        assertUpdateNotFound(EXPENSES, expenseId, entry(ownExpenseType));
        assertUpdateNotFound(INCOMES, incomeId, entry(ownIncomeType));

        assertThat(everythingOfAna()).isEqualTo(before);
    }

    @Test
    void shouldRejectCreationUsingRecordOfAnotherUser() throws Exception {
        assertSameAsUnknown(bruno.post(EXPENSE_TYPES, type("Luz", classificationId)),
                bruno.post(EXPENSE_TYPES, type("Luz", UNKNOWN_ID)), 422);
        assertSameAsUnknown(bruno.post(EXPENSES, entry(expenseTypeId)), bruno.post(EXPENSES, entry(UNKNOWN_ID)), 422);
        assertSameAsUnknown(bruno.post(INCOMES, entry(incomeTypeId)), bruno.post(INCOMES, entry(UNKNOWN_ID)), 422);
    }

    @Test
    void shouldRejectUpdateUsingRecordOfAnotherUser() throws Exception {
        long expenseType = create(bruno, EXPENSE_TYPES, type("Luz", null)).get("id").asLong();
        long incomeType = create(bruno, INCOME_TYPES, "{\"name\": \"Bônus\"}").get("id").asLong();
        long expense = create(bruno, EXPENSES, entry(expenseType)).get(0).get("id").asLong();
        long income = create(bruno, INCOMES, entry(incomeType)).get(0).get("id").asLong();

        assertThat(bruno.put(EXPENSE_TYPES + "/" + expenseType, type("Luz", classificationId)).statusCode())
                .isEqualTo(422);
        assertThat(bruno.put(EXPENSES + "/" + expense, entry(expenseTypeId)).statusCode()).isEqualTo(422);
        assertThat(bruno.put(INCOMES + "/" + income, entry(incomeTypeId)).statusCode()).isEqualTo(422);
    }

    @Test
    void shouldAllowSameNamesForDifferentUsers() throws Exception {
        create(bruno, CLASSIFICATIONS, "{\"name\": \"Fixo\"}");
        create(bruno, EXPENSE_TYPES, type("Mercado", null));
        create(bruno, INCOME_TYPES, "{\"name\": \"Mercado\"}");

        assertThat(bruno.post(EXPENSE_TYPES, type("mercado", null)).statusCode()).isEqualTo(409);
    }

    @Test
    void shouldShowOnlyOwnValuesInReports() throws Exception {
        JsonNode report = read(bruno, "/api/reports/annual?year=2020");
        assertThat(report.get("rows")).isEmpty();
        for (String line : new String[] {"incomeTotals", "expenseTotals", "balance"}) {
            assertThat(report.get(line).get("total").decimalValue()).as(line).isZero();
        }
        assertThat(read(bruno, "/api/reports/years").toString()).doesNotContain("2020");

        JsonNode reportOfAna = read(ana, "/api/reports/annual?year=2020");
        assertThat(reportOfAna.get("rows")).hasSize(1);
        assertThat(reportOfAna.get("expenseTotals").get("total").decimalValue()).isEqualByComparingTo("50");
        assertThat(read(ana, "/api/reports/years").toString()).contains("2020");
    }

    @Test
    void shouldRejectUserIdInBody() throws Exception {
        String user = "{\"userId\": 1, ";
        assertUserIdRejected(CLASSIFICATIONS, classificationId, user + "\"name\": \"A\"}");
        assertUserIdRejected(EXPENSE_TYPES, expenseTypeId, user + "\"name\": \"A\"}");
        assertUserIdRejected(INCOME_TYPES, incomeTypeId, user + "\"name\": \"A\"}");
        assertUserIdRejected(EXPENSES, expenseId, user + entry(expenseTypeId).substring(1));
        assertUserIdRejected(INCOMES, incomeId, user + entry(incomeTypeId).substring(1));
    }

    @Test
    void shouldNeverShowUserId() throws Exception {
        assertThat(everythingOfAna()).contains("Mercado").doesNotContainIgnoringCase("userId");
        assertThat(ana.get("/api/auth/me").body()).doesNotContain("\"id\"", "userId");
    }

    /** Second layer: the database itself refuses the link, even if the code made a mistake. */
    @ParameterizedTest
    @CsvSource({
            "expense, expense_type_id, expense_type, fk_expense_expense_type",
            "income, income_type_id, income_type, fk_income_income_type"})
    void shouldRefuseInDatabaseEntryWithTypeOfAnotherUser(String table, String column, String typeTable,
            String constraint) {
        String insert = """
                insert into %s (user_id, %s, amount, entry_date, created_at)
                select u.id, t.id, 10, date '2026-01-10', now() from app_user u, %s t where u.email = ?
                """.formatted(table, column, typeTable);

        assertThat(jdbc.update(insert, "ana@example.com")).isEqualTo(1);
        assertThatThrownBy(() -> jdbc.update(insert, "bruno@example.com"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(constraint);
    }

    @Test
    void shouldRefuseInDatabaseTypeWithClassificationOfAnotherUser() {
        String insert = """
                insert into expense_type (user_id, name, classification_id, created_at)
                select u.id, 'Luz', c.id, now() from app_user u, expense_classification c where u.email = ?
                """;

        assertThat(jdbc.update(insert, "ana@example.com")).isEqualTo(1);
        assertThatThrownBy(() -> jdbc.update(insert, "bruno@example.com"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_expense_type_classification");
    }

    private void assertUpdateNotFound(String path, long id, String body) throws Exception {
        assertSameAsUnknown(bruno.put(path + "/" + id, body), bruno.put(path + "/" + UNKNOWN_ID, body), 404);
    }

    /** Compares the whole answer, except the address, which has the id. */
    private void assertSameAsUnknown(HttpResponse<String> response, HttpResponse<String> unknown, int status) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(unknown.statusCode()).isEqualTo(status);
        assertThat(withoutAddress(response)).isEqualTo(withoutAddress(unknown));
    }

    private static String withoutAddress(HttpResponse<String> response) {
        return response.body().replaceAll("\"instance\":\"[^\"]*\"", "");
    }

    private void assertUserIdRejected(String path, long id, String body) throws Exception {
        for (HttpResponse<String> response : List.of(ana.post(path, body), ana.put(path + "/" + id, body))) {
            assertThat(response.statusCode()).as(path).isEqualTo(400);
            assertThat(response.body()).as(path).contains("\"field\":\"userId\"");
        }
    }

    private String everythingOfAna() throws Exception {
        StringBuilder everything = new StringBuilder();
        for (String path : new String[] {CLASSIFICATIONS, EXPENSE_TYPES, INCOME_TYPES, EXPENSES, INCOMES,
                EXPENSES + "/" + expenseId, INCOMES + "/" + incomeId, "/api/reports/annual?year=2020"}) {
            everything.append(read(ana, path)).append('\n');
        }
        return everything.toString();
    }

    private BrowserSession loggedIn(String name, String email) throws Exception {
        BrowserSession session = new BrowserSession(port);
        assertThat(session.register(name, email, "12345678").statusCode()).isEqualTo(201);
        assertThat(session.login(email, "12345678").statusCode()).isEqualTo(204);
        session.get("/api/auth/me"); // the CSRF token changes after the login
        return session;
    }

    private JsonNode create(BrowserSession session, String path, String body) throws Exception {
        HttpResponse<String> response = session.post(path, body);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return json.readTree(response.body());
    }

    private JsonNode read(BrowserSession session, String path) throws Exception {
        HttpResponse<String> response = session.get(path);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json.readTree(response.body());
    }

    private static String type(String name, Long classificationId) {
        return "{\"name\": \"%s\", \"classificationId\": %s}".formatted(name, classificationId);
    }

    /** In a year that only Ana has, so that it would be noticed in the reports. */
    private static String entry(long typeId) {
        return "{\"typeId\": %d, \"amount\": 50.00, \"entryDate\": \"2020-01-10\"}".formatted(typeId);
    }

}
