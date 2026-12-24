package edu.cse443.gherkingen.persistence;

/** Reports that stored data could not be read or written. */
public final class PersistenceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
