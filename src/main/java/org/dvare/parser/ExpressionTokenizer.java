package org.dvare.parser;

import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.exceptions.parser.IllegalLiteralException;
import org.dvare.expression.literal.LiteralType;
import org.dvare.expression.operation.OperationType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExpressionTokenizer {
    private static final List<String> SYMBOLS;
    private static final Set<String> KEYWORDS;
    private static final Pattern DATE = Pattern.compile(
            "(?:" + LiteralType.dateTime + "|" + LiteralType.date + "|" + LiteralType.date2 + ")(?![0-9])");

    static {
        Set<String> keywords = new HashSet<>();
        List<String> symbols = new ArrayList<>();
        for (OperationType type : OperationType.values()) {
            for (String token : type.getTokens()) {
                if (!Character.isLetterOrDigit(token.charAt(0))) {
                    symbols.add(token);
                } else {
                    keywords.add(token);
                }
            }
        }
        symbols.sort(Comparator.comparingInt(String::length).reversed());
        SYMBOLS = List.copyOf(symbols);
        KEYWORDS = Set.copyOf(keywords);
    }

    /** Commas, chain arrows and comments separate tokens but are omitted from the parser input. */
    public static String[] toToken(String expression) throws ExpressionParseException {
        if (expression == null || expression.isEmpty()) {
            return null;
        }
        return new Scanner(expression).tokenize();
    }

    /** Each scan owns its cursor and parsing context. */
    private static final class Scanner {
        private final String expression;
        private final Matcher dateMatcher;
        private final List<String> tokens = new ArrayList<>();
        private int position;
        private boolean expectingOperand = true;
        private boolean inDateArguments;

        private Scanner(String expression) {
            this.expression = expression;
            this.dateMatcher = DATE.matcher(expression);
        }

        private String[] tokenize() throws ExpressionParseException {
            while (hasNext()) {
                readNextToken();
            }
            return tokens.toArray(new String[0]);
        }

        private void readNextToken() throws ExpressionParseException {
            if (Character.isWhitespace(current())) {
                advance();
                return;
            }
            if (startsWith("/*")) {
                skipComment();
                return;
            }
            if (isSeparator()) {
                skipSeparator();
                return;
            }
            if (current() == '\'') {
                addLiteral(readStringLiteral());
                return;
            }
            if (current() == '{') {
                addLiteral(readRegexLiteral());
                return;
            }
            if (Character.isDigit(current()) || isNegativeNumber()) {
                addLiteral(readNumberOrDate());
                return;
            }

            String operator = peekOperator();
            if (operator != null) {
                readOperator(operator);
                return;
            }
            readIdentifier();
        }

        private boolean hasNext() {
            return position < expression.length();
        }

        private char current() {
            return expression.charAt(position);
        }

        private char advance() {
            return expression.charAt(position++);
        }

        private boolean startsWith(String text) {
            return expression.startsWith(text, position);
        }

        private boolean isSeparator() {
            return current() == ',' || startsWith("->");
        }

        private void skipSeparator() {
            position += current() == ',' ? 1 : 2;
            expectingOperand = true;
        }

        private void skipComment() throws ExpressionParseException {
            int end = expression.indexOf("*/", position + 2);
            if (end < 0) {
                throw new ExpressionParseException("Unterminated comment at position " + position);
            }
            position = end + 2;
        }

        private void addLiteral(String literal) {
            tokens.add(literal);
            expectingOperand = false;
        }

        private String readStringLiteral() throws IllegalLiteralException {
            int start = position;
            advance(); // Opening quote
            while (hasNext()) {
                char c = advance();
                if (c == '\\' && hasNext()) {
                    advance();
                } else if (c == '\'') {
                    return expression.substring(start, position);
                }
            }
            throw unterminatedLiteral(start);
        }

        private String readRegexLiteral() throws IllegalLiteralException {
            int start = position;
            advance(); // Opening brace
            int braceDepth = 1;
            boolean inCharacterClass = false;
            while (hasNext()) {
                char c = advance();
                if (c == '\\' && hasNext()) {
                    advance();
                    continue;
                }
                if (inCharacterClass) {
                    inCharacterClass = c != ']';
                    continue;
                }
                // Braces in quantifiers such as {2,4} belong to the pattern.
                if (c == '[') {
                    inCharacterClass = true;
                } else if (c == '{') {
                    braceDepth++;
                } else if (c == '}') {
                    braceDepth--;
                    if (braceDepth == 0) {
                        return expression.substring(start, position);
                    }
                }
            }
            throw unterminatedLiteral(start);
        }

        private IllegalLiteralException unterminatedLiteral(int start) {
            return new IllegalLiteralException(expression.substring(start), "Unterminated literal at position " + start);
        }

        private boolean isNegativeNumber() {
            return expectingOperand && current() == '-' && position + 1 < expression.length()
                    && Character.isDigit(expression.charAt(position + 1));
        }

        private String readNumberOrDate() {
            // Match the entire date before treating its hyphens as subtraction.
            if (dateMatcher.region(position, expression.length()).lookingAt()) {
                position = dateMatcher.end();
                return dateMatcher.group().trim();
            }
            return readBareToken();
        }

        private String peekOperator() {
            if (Character.isLetterOrDigit(current())) {
                return null;
            }
            // SYMBOLS is sorted longest first so >= wins over >.
            for (String symbol : SYMBOLS) {
                if (startsWith(symbol)) {
                    return symbol;
                }
            }
            return null;
        }

        private void readOperator(String operator) {
            if ("(".equals(operator)) {
                inDateArguments = followsDateFunction();
            } else if (")".equals(operator)) {
                inDateArguments = false;
            }
            tokens.add(operator);
            position += operator.length();
            expectingOperand = !")".equals(operator) && !"]".equals(operator);
        }

        private boolean followsDateFunction() {
            if (tokens.isEmpty()) {
                return false;
            }
            String name = tokens.get(tokens.size() - 1);
            return "date".equalsIgnoreCase(name) || "dateTime".equalsIgnoreCase(name);
        }

        private void readIdentifier() {
            String word = readBareToken();
            tokens.add(word);
            expectingOperand = KEYWORDS.contains(word) || ":".equals(word);
        }

        private String readBareToken() {
            int start = position;
            advance(); // Include the leading sign of a negative number.
            while (hasNext() && !isBoundary()) {
                advance();
            }
            return expression.substring(start, position);
        }

        private boolean isBoundary() {
            if (Character.isWhitespace(current()) || isSeparator() || startsWith("/*")) {
                return true;
            }
            if (current() == '\'' || current() == '{') {
                return true;
            }
            // Both date values and format strings can contain '-' or '/'.
            if (inDateArguments && (current() == '-' || current() == '/')) {
                return false;
            }
            return peekOperator() != null;
        }
    }

    public static String toString(String[] tokens, int pos) {
        return toString(tokens, pos, 0);
    }

    public static String toString(String[] tokens, int pos, int startIndex) {
        StringBuilder stringBuilder = new StringBuilder();

        if (startIndex < 0) {
            startIndex = 0;
        }

        if (tokens.length >= pos + 1) {
            pos++;
        }

        for (int i = startIndex; i < pos; i++) {
            stringBuilder.append(tokens[i]);
            stringBuilder.append(" ");
        }
        return stringBuilder.toString().trim();
    }

    public static String toString(String[] tokens) {
        StringBuilder stringBuilder = new StringBuilder();

        for (String token : tokens) {
            stringBuilder.append(token);
            stringBuilder.append(" ");
        }
        return stringBuilder.toString().trim();
    }


}

