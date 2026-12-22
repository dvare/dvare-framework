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

    private static String operatorAt(String input, int position) {
        if (Character.isLetterOrDigit(input.charAt(position))) {
            return null;
        }
        for (String symbol : SYMBOLS) {
            if (input.startsWith(symbol, position)) {
                return symbol;
            }
        }
        return null;
    }

    /** Commas, chain arrows and comments separate tokens but are omitted from the parser input. */
    public static String[] toToken(String expr) throws ExpressionParseException {
        if (expr == null || expr.isEmpty()) {
            return null;
        }

        List<String> tokens = new ArrayList<>();
        Matcher date = DATE.matcher(expr);
        boolean dateArguments = false;
        boolean expectOperand = true;
        int pos = 0;
        while (pos < expr.length()) {
            char current = expr.charAt(pos);
            if (Character.isWhitespace(current)) {
                pos++;
            } else if (current == ',' || expr.startsWith("->", pos)) {
                pos += current == ',' ? 1 : 2;
                expectOperand = true;
            } else if (expr.startsWith("/*", pos)) {
                int end = expr.indexOf("*/", pos + 2);
                if (end < 0) {
                    throw new ExpressionParseException("Unterminated comment at position " + pos);
                }
                pos = end + 2;
            } else if (current == '\'' || current == '{') {
                int end = literalEnd(expr, pos);
                tokens.add(expr.substring(pos, end));
                pos = end;
                expectOperand = false;
            } else if (Character.isDigit(current) && date.region(pos, expr.length()).lookingAt()) {
                tokens.add(date.group().trim());
                pos = date.end();
                expectOperand = false;
            } else {
                boolean negative = expectOperand && current == '-' && pos + 1 < expr.length()
                        && Character.isDigit(expr.charAt(pos + 1));
                String operator = negative ? null : operatorAt(expr, pos);
                if (operator != null) {
                    if ("(".equals(operator) && !tokens.isEmpty()) {
                        String name = tokens.get(tokens.size() - 1);
                        dateArguments = "date".equalsIgnoreCase(name) || "dateTime".equalsIgnoreCase(name);
                    } else if (")".equals(operator)) {
                        dateArguments = false;
                    }
                    tokens.add(operator);
                    pos += operator.length();
                    expectOperand = !")".equals(operator) && !"]".equals(operator);
                } else {
                    int start = pos++;
                    while (pos < expr.length() && !isBoundary(expr, pos, dateArguments)) {
                        pos++;
                    }
                    String word = expr.substring(start, pos);
                    tokens.add(word);
                    expectOperand = KEYWORDS.contains(word) || ":".equals(word);
                }
            }
        }
        return tokens.toArray(new String[0]);
    }

    private static boolean isBoundary(String input, int pos, boolean dateArguments) {
        char c = input.charAt(pos);
        if (Character.isWhitespace(c) || c == ',' || c == '\'' || c == '{'
                || input.startsWith("->", pos) || input.startsWith("/*", pos)) {
            return true;
        }
        // Date values and format strings may both contain arithmetic symbols.
        if (dateArguments && (c == '-' || c == '/')) {
            return false;
        }
        return operatorAt(input, pos) != null;
    }

    private static int literalEnd(String input, int start) throws IllegalLiteralException {
        boolean regex = input.charAt(start) == '{';
        int depth = 1;
        boolean characterClass = false;
        for (int pos = start + 1; pos < input.length(); pos++) {
            char c = input.charAt(pos);
            if (c == '\\') {
                pos++;
            } else if (!regex && c == '\'') {
                return pos + 1;
            } else if (regex && c == '[') {
                characterClass = true;
            } else if (regex && c == ']') {
                characterClass = false;
            } else if (regex && !characterClass && c == '{') {
                depth++;
            } else if (regex && !characterClass && c == '}') {
                depth--;
                if (depth == 0) {
                    return pos + 1;
                }
            }
        }
        throw new IllegalLiteralException(input.substring(start), "Unterminated literal at position " + start);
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

