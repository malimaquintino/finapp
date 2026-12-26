package quintino.finapp.shared.error;

/** The request is well formed but breaks a business rule (422). The message is shown to the user, so it must be in Portuguese. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }

}
