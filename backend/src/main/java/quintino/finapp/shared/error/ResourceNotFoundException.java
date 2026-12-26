package quintino.finapp.shared.error;

/** The requested record does not exist (404). The message is shown to the user, so it must be in Portuguese. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

}
