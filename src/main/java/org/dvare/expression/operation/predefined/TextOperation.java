package org.dvare.expression.operation.predefined;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.literal.BooleanLiteral;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.StringLiteral;
import org.dvare.expression.operation.OperationType;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public abstract class TextOperation extends ValueOperation {
    private static final Pattern WORD = Pattern.compile("(?U)\\S+");

    protected TextOperation(OperationType type, int arguments) {
        super(type, arguments);
    }

    public abstract TextOperation copy();

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        LiteralExpression<?> input = interpretOperand(leftOperand, instances);
        if (input.getValue() == null) {
            return input;
        }
        String value = text(input.getValue());
        Object argument = rightOperand.isEmpty() ? null : rightOperand.get(0).interpret(instances).getValue();
        return switch (operationType) {
            case CAPITALIZE -> new StringLiteral(capitalize(value));
            case TITLE_CASE -> new StringLiteral(WORD.matcher(value).replaceAll(
                    match -> java.util.regex.Matcher.quoteReplacement(capitalize(match.group()))));
            case WORD_COUNT -> new IntegerLiteral((int) WORD.matcher(value).results().count());
            case REPEAT -> new StringLiteral(repeat(value, count(argument)));
            case PAD_LEFT -> new StringLiteral(pad(value, count(argument),
                    text(rightOperand.get(1).interpret(instances).getValue())));
            case MATCHES -> matches(value, text(argument));
            case SUBSTRING_BEFORE, SUBSTRING_AFTER -> new StringLiteral(splitAt(value, text(argument)));
            default -> throw new IllegalStateException(operationType.name());
        };
    }

    /** Capitalize the first Unicode code point while preserving the remaining text. */
    private String capitalize(String value) {
        if (value.isEmpty()) {
            return value;
        }
        int first = value.codePointAt(0);
        return Character.toString(Character.toTitleCase(first)) + value.substring(Character.charCount(first));
    }

    /** Return the original text when the delimiter is absent. */
    private String splitAt(String value, String delimiter) {
        int index = value.indexOf(delimiter);
        if (index < 0) {
            return value;
        }
        return operationType == OperationType.SUBSTRING_BEFORE
                ? value.substring(0, index) : value.substring(index + delimiter.length());
    }

    /** Validate the width or repetition count before allocating output. */
    private int count(Object argument) throws InterpretException {
        if (argument instanceof Integer number && number >= 0) {
            return number;
        }
        throw new InterpretException(getSymbols().get(0) + " requires a non-negative integer");
    }

    /** Bound expansion from rules such as repeat(1000000000). */
    private String repeat(String value, int count) throws InterpretException {
        if ((long) value.length() * count > 1_000_000) {
            throw new InterpretException("Repeated text exceeds one million characters");
        }
        return value.repeat(count);
    }

    /** Pad to the given code point width without truncating longer strings. */
    private String pad(String value, int width, String fill) throws InterpretException {
        if (fill.codePointCount(0, fill.length()) != 1) {
            throw new InterpretException("padLeft requires one padding character");
        }
        return repeat(fill, Math.max(0, width - value.codePointCount(0, value.length()))) + value;
    }

    /** Require a full match, for example 'abc' matches '[a-z]+'. */
    private BooleanLiteral matches(String value, String regex) throws InterpretException {
        try {
            return new BooleanLiteral(value.matches(regex));
        } catch (PatternSyntaxException error) {
            throw new InterpretException("Invalid regular expression: " + error.getDescription());
        }
    }
}
