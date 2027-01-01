package todo.repository;

/** The data store could not be read or written. This is not the same as "nothing found". */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
