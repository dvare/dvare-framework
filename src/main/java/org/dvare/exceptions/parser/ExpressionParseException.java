package org.dvare.exceptions.parser;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public class ExpressionParseException extends Exception {
    private int position = -1;
    private int tokenIndex = -1;

    /** Zero-based character offset in the input, or its length for missing input at the end. */
    public int getPosition() {
        return position;
    }

    /** Record the innermost failing token before unwinding nested operations. */
    public ExpressionParseException atToken(int index) {
        if (tokenIndex < 0) {
            tokenIndex = index;
        }
        return this;
    }

    /** Return the failing token index, or the caller's index if no child reported one. */
    public int tokenIndexOr(int fallback) {
        return tokenIndex < 0 ? fallback : tokenIndex;
    }

    /** Attach the original character offset without losing the exception subtype. */
    public ExpressionParseException atPosition(int offset) {
        if (position < 0) {
            position = offset;
        }
        return this;
    }

    @Override
    public String getMessage() {
        String message = super.getMessage();
        return position < 0 ? message : message + " at position " + position;
    }

    public ExpressionParseException() {
    }

    public ExpressionParseException(String message) {
        super(message);
    }

    public ExpressionParseException(Throwable cause) {
        super(cause);
    }

    public ExpressionParseException(String message, Throwable cause) {
        super(message, cause);
    }

    public ExpressionParseException(String message, Throwable cause,
                                    boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }
}
