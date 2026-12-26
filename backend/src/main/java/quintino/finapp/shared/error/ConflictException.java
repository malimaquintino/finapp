package quintino.finapp.shared.error;

/** The request conflicts with existing data, such as a duplicated name (409). The message is shown to the user, so it must be in Portuguese. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }

}
