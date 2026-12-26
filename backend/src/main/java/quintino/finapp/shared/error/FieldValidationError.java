package quintino.finapp.shared.error;

/** One item of the "errors" property returned when validation fails. */
public record FieldValidationError(String field, String message) {
}
