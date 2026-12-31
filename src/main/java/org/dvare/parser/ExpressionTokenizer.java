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
import java.util.function.Predicate;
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

    /** Splits expressions such as {@code items->size()} into tokens, omitting separators and comments. */
    public static String[] toToken(String expression) throws ExpressionParseException {
        if (expression == null || expression.isEmpty()) {
            return null;
        }
        return tokenize(expression, null);
    }

    /** Record offsets during scanning so repeated tokens and skipped comments stay unambiguous. */
    static String[] tokenize(String expression, List<Integer> offsets) throws ExpressionParseException {
        return tokenize(expression, offsets, name -> false);
    }

    /** Keep argument commas in registered calls such as combine(a, b). */
    static String[] tokenize(String expression, List<Integer> offsets, Predicate<String> registered)
            throws ExpressionParseException {
        return new Scanner(expression, registered).tokenize(offsets);
    }

    /** Each scan owns its cursor and parsing context. */
    private static final class Scanner {
        private final String expression;
        private final Predicate<String> registered;
        private final Matcher dateMatcher;
        private final List<String> tokens = new ArrayList<>();
        private int position;
        private boolean expectingOperand = true;
        private boolean inDateArguments;
        private boolean pendingArrow;
        private final Set<String> ruleFunctions = new HashSet<>();
        private final java.util.Deque<Boolean> commaScopes = new java.util.ArrayDeque<>();

        /** Starts a fresh scan at the first character of an expression such as {@code a+2}. */
        private Scanner(String expression, Predicate<String> registered) {
            this.registered = registered;
            this.expression = expression;
            this.dateMatcher = DATE.matcher(expression);
        }

        /** Scans the entire expression, turning {@code a+2} into three tokens. */
        private String[] tokenize(List<Integer> offsets) throws ExpressionParseException {
            while (hasNext()) {
                int start = position;
                int count = tokens.size();
                readNextToken();
                if (offsets != null && count != tokens.size()) {
                    offsets.add(start);
                    pendingArrow = false;
                }
            }
            if (offsets != null && pendingArrow) {
                throw new ExpressionParseException("Expected operation after ->").atPosition(position);
            }
            return tokens.toArray(new String[0]);
        }

        /** Reads one token, such as {@code >=}, or skips whitespace, a separator or a comment. */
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

        /** Returns true while input remains, including the last character in {@code a+2}. */
        private boolean hasNext() {
            return position < expression.length();
        }

        /** Returns the character under the cursor, such as {@code +} in {@code a+2}, without moving. */
        private char current() {
            return expression.charAt(position);
        }

        /** Returns the current character and moves past it, for example from {@code +} to {@code 2} in {@code a+2}. */
        private char advance() {
            return expression.charAt(position++);
        }

        /** Checks whether text such as {@code ->} begins at the cursor without consuming it. */
        private boolean startsWith(String text) {
            return expression.startsWith(text, position);
        }

        /** Recognizes the comma in {@code [1,2]} or the chain arrow in {@code items->size()}. */
        private boolean isSeparator() {
            return current() == ',' || startsWith("->");
        }

        /** Consumes a separator such as {@code ->} without adding it to the token list. */
        private void skipSeparator() {
            if (current() == ',' && Boolean.TRUE.equals(commaScopes.peek())) {
                tokens.add(",");
                expectingOperand = true;
            }
            pendingArrow = current() != ',';
            position += current() == ',' ? 1 : 2;
            expectingOperand = true;
        }

        /** Skips a block comment beginning with {@code /*} and reports its position if it never closes. */
        private void skipComment() throws ExpressionParseException {
            int end = expression.indexOf("*/", position + 2);
            if (end < 0) {
                throw new ExpressionParseException("Unterminated comment").atPosition(position);
            }
            position = end + 2;
        }

        /** Adds a value such as {@code 5} so a following minus sign in {@code 5-2} means subtraction. */
        private void addLiteral(String literal) {
            tokens.add(literal);
            expectingOperand = false;
        }

        /** Reads {@code 'John Doe'} as one token, preserving the quotes, whitespace and escapes. */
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

        /** Reads a pattern such as {@code {[A-Z]{2,4}}} as one token, including nested braces. */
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

        /** Creates a parse error at the opening delimiter of an incomplete literal such as {@code 'abc}. */
        private IllegalLiteralException unterminatedLiteral(int start) {
            IllegalLiteralException error = new IllegalLiteralException(expression.substring(start), "Unterminated literal");
            error.atPosition(start);
            return error;
        }

        /** Checks whether the minus sign starts a number, as in {@code 3*-2}, or subtracts, as in {@code 3-2}. */
        private boolean isNegativeNumber() {
            return expectingOperand && current() == '-' && position + 1 < expression.length()
                    && Character.isDigit(expression.charAt(position + 1));
        }

        /** Reads a number such as {@code -2.5} or a complete date such as {@code 12-05-2016}. */
        private String readNumberOrDate() {
            // Match the entire date before treating its hyphens as subtraction.
            if (dateMatcher.region(position, expression.length()).lookingAt()) {
                position = dateMatcher.end();
                return dateMatcher.group().trim();
            }
            return readBareToken();
        }

        /** Finds the longest matching operator, such as {@code >=} before {@code >}, without moving the cursor. */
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

        /** Consumes an operator and updates the context, for example entering date arguments at {@code date(}. */
        private void readOperator(String operator) {
            if ("(".equals(operator)) {
                String previous = tokens.isEmpty() ? "" : tokens.get(tokens.size() - 1);
                if (tokens.size() >= 2 && "FUNCTION".equals(tokens.get(tokens.size() - 2))) {
                    ruleFunctions.add(previous);
                }
                commaScopes.push(OperationType.PRINT.getTokens().contains(previous) || registered.test(previous) || ruleFunctions.contains(previous) || java.util.Set.of("TupleList", "tupleList", "Tuple", "toTuple",
                        "select", "sort", "Sort", "take", "skip",
                        "containsAny", "containsNone", "coalesce", "Coalesce", "weightedMean", "groupBy").contains(previous));
                inDateArguments = followsDateFunction();
            } else if (")".equals(operator)) {
                commaScopes.poll();
                inDateArguments = false;
            } else if ("[".equals(operator)) {
                commaScopes.push(false);
            } else if ("]".equals(operator)) {
                commaScopes.poll();
            }
            tokens.add(operator);
            position += operator.length();
            expectingOperand = !")".equals(operator) && !"]".equals(operator);
        }

        /** Checks whether the opening parenthesis follows {@code date} or {@code dateTime}. */
        private boolean followsDateFunction() {
            if (tokens.isEmpty()) {
                return false;
            }
            String name = tokens.get(tokens.size() - 1);
            return "date".equalsIgnoreCase(name) || "dateTime".equalsIgnoreCase(name);
        }

        /** Records a name such as {@code age} or a keyword such as {@code gt} in {@code age gt -2}. */
        private void readIdentifier() {
            String word = readBareToken();
            tokens.add(word);
            expectingOperand = KEYWORDS.contains(word) || "WHEN".equals(word) || ":".equals(word);
        }

        /** Reads unquoted text such as {@code self.age} up to the next token boundary. */
        private String readBareToken() {
            int start = position;
            advance(); // Include the leading sign of a negative number.
            while (hasNext() && !isBoundary()) {
                advance();
            }
            return expression.substring(start, position);
        }

        /** Checks for a token boundary such as {@code +} after {@code age} in {@code age+1}. */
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
            return !startsWith("?.") && peekOperator() != null;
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

