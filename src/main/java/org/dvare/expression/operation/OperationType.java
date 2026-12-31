package org.dvare.expression.operation;

import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
public enum OperationType {

    BINDING("def", "Def", "DEF", "let", "Let", "LET"),
    ASSIGN(":=", "assign", "update"),

    SEPARATOR(";", "along"),
    PRINT("print", "Print", "Log", "log", "debug"),

    RANGE(".."),
    LIST_START("["),
    LIST_END("]"),

    PRIORITY_START("("),
    RIGHT_END(")"),

    INVOKE("Invoke", "invoke"),
    FUNCTION("Function", "function", "fun"),

    MATCH("match", "Match"),
    CONTAINS_ANY("containsAny"),
    CONTAINS_NONE("containsNone"),
    CONTAINS_ONLY("containsOnly", "ContainsOnly", "insideComb", "InsideComb"),
    CONTAINS_ALL("containsAll", "ContainsAll", "combExists", "CombExists"),
    CONTAINS_EXACTLY("containsExactly", "ContainsExactly", "insideExistsComb", "InsideExistsComb"),

    DATE("Date", "date"),
    DATE_TIME("DateTime", "dateTime"),
    TO_DAY("today"),

    POWER("^", "Pow", "pow"),
    NOT("not", "NOT", "Not", "!"),
    AND("and", "AND", "And", "&&"),
    OR("or", "OR", "||"),
    IMPLIES("implies", "Implies", "=>"),

    EQUAL("=", "eq"),
    NOT_EQUAL("!=", "ne", "<>"),
    LESS("<", "lt"),
    LESS_EQUAL("<=", "le"),
    GREATER(">", "gt"),
    GREATER_EQUAL(">=", "ge"),
    IN("in", "IN", "In"),
    NOT_IN("notIn", "NOTIN", "NotIn"),
    BETWEEN("between", "Between"),
    MUL("*", "Mul", "mul"),
    DIVIDE("/", "Div", "div"),
    ADD("+", "Add", "add"),
    SUBTRACT("-", "Sub", "sub"),
    MAX("Max", "max"),
    MIN("Min", "min"),


    TO_INTEGER("toInteger", "ToInteger"),
    TO_STRING("toString", "ToString"),
    TO_Boolean("toBoolean", "ToBoolean"),
    TO_DATE("ToDate", "toDate"),

    ADD_YEARS("AddYears", "addYears"),
    ADD_MONTHS("AddMonths", "addMonths"),
    ADD_DAYS("AddDays", "addDays"),

    SUB_YEARS("SubYears", "subYears"),
    SUB_MONTHS("SubMonths", "subMonths"),
    SUB_DAYS("SubDays", "subDays"),

    SET_YEAR("SetYear", "setYear"),
    SET_MONTH("SetMonth", "setMonth"),
    SET_DAY("SetDay", "setDay"),

    GET_YEAR("GetYear", "getYear", "GetYears", "getYears"),

    LENGTH("Length", "length"),
    IS_NULL("isNull", "IsNull"),
    COALESCE("coalesce", "Coalesce", "??"),
    IS_BLANK("isBlank", "IsBlank"),
    TO_UPPER_CASE("toUpperCase", "ToUpperCase"),
    TO_LOWER_CASE("toLowerCase", "ToLowerCase"),
    REPLACE("replace", "Replace"),
    SPLIT("split", "Split"),
    TO_DECIMAL("toDecimal", "ToDecimal"),
    ROUND("round", "Round"),
    ABS("abs", "Abs"),
    TRIM("Trim", "trim"),
    CAPITALIZE("capitalize"),
    TITLE_CASE("titleCase"),
    WORD_COUNT("wordCount"),
    REPEAT("repeat"),
    PAD_LEFT("padLeft"),
    MATCHES("matches"),
    SUBSTRING_BEFORE("substringBefore"),
    SUBSTRING_AFTER("substringAfter"),
    SUBSTRING("substring", "Substring"),
    APPEND("append", "Append"),
    PREPEND("prepend", "Prepend"),
    CONTAINS("contains", "Contains"),
    STARTS_WITH("startsWith", "Startswith", "StartsWith", "startswith"),
    ENDS_WITH("endsWith", "Endswith", "EndsWith", "endswith"),


    TERNARY("?"),
    CASE("CASE"),
    IF("IF", "if"),
    THEN("THEN", "then"),
    ELSE("ELSE", "else"),
    ENDIF("ENDIF", "endif"),

    ALL_MATCH("allMatch", "AllMatch"),
    ANY_MATCH("anyMatch", "AnyMatch"),
    NONE_MATCH("noneMatch", "NoneMatch"),
    COLLECT("collect", "Collect"),

    VALUES("Values", "values", "rights"),
    FIND_FIRST("findFirst"),
    FIND_LAST("findLast"),
    PARTITION("partition"),
    REVERSE("reverse"),
    FLATTEN("flatten"),
    FILTER("filter", "Filter"),
    MAP("map", "Map"),
    SORT("Sort", "sort"),
    TAKE("take"),
    SKIP("skip"),
    DISTINCT("Distinct", "distinct"),
    GET_ITEM("GetItem", "getItem", "GetRow", "getRow"),
    HAS_ITEM("HasItem", "hasItem", "HasRow", "hasRow"),
    ITEM_POSITION("ItemPosition", "itemPosition", "itemPos", "indexOf"),
    JOIN("Join", "join"),

    FIRST("First", "first"),
    LAST("Last", "last"),
    SIZE("Size", "size"),
    NOT_EMPTY("notEmpty", "NotEMPTY"),
    DROP_NULLS("dropNulls"),
    IS_EMPTY("isEmpty", "ISEMPTY"),

    MAXIMUM("Maximum", "maximum"),
    MINIMUM("Minimum", "minimum"),
    MEAN("Mean", "mean", "Avg", "avg"),
    MEDIAN("Median", "median"),
    MODE("Mode", "mode"),
    COUNT("count"),
    SHORTEST("shortest"),
    LONGEST("longest"),
    WEIGHTED_MEAN("weightedMean"),
    SUM_BY("sumBy"),
    MEAN_BY("meanBy"),
    MAX_BY("maxBy"),
    MIN_BY("minBy"),
    DISTINCT_BY("distinctBy"),
    COUNT_BY("countBy"),
    GROUP_BY("groupBy"),
    SUM("Sum", "sum"),


    PAIR_LIST("Pair", "pair", "PairList", "pairList"),
    TO_PAIR("toPair", "ToPair"),
    KEYS("Keys", "keys", "lefts"),
    TO_KEY("toKey", "ToKey", "getKey", "GetKey"),
    TO_VALUE("toValue", "ToValue", "getValue", "GetValue"),

    TRIPLE_LIST("Triple", "triple", "TripleList", "tripleList"),
    TO_TRIPLE("toTriple", "ToTriple"),
    TO_LEFT("toLeft", "ToLeft", "getLeft", "GetLeft"),
    TO_MIDDLE("toMiddle", "ToMiddle", "getMiddle", "GetMiddle"),
    TO_RIGHT("toRight", "ToRight", "getRight", "GetRight"),
    TUPLE_LIST("TupleList", "tupleList", "Tuple"),
    TO_TUPLE("toTuple"),
    TUPLE_GET("get"),
    TUPLE_SELECT("select"),
    MIDDLES("Middles", "middles");

    /** Higher numbers bind more tightly, as multiplication does in 1 + 2 * 3. */
    int precedence() {
        return switch (this) {
            case IMPLIES -> 1;
            case OR -> 2;
            case AND -> 3;
            case NOT -> 4;
            case EQUAL, NOT_EQUAL, LESS, LESS_EQUAL, GREATER, GREATER_EQUAL, IN, NOT_IN, BETWEEN -> 5;
            case ADD, SUBTRACT -> 6;
            case MUL, DIVIDE -> 7;
            case POWER -> 8;
            default -> 0;
        };
    }

    /** Accept the initial preview spelling END while printing ENDCASE consistently. */
    public static boolean closesCase(String token) {
        return "ENDCASE".equals(token) || "END".equals(token);
    }

    public static boolean isTupleCall(String token) {
        return TUPLE_LIST.tokens.contains(token) || TO_TUPLE.tokens.contains(token)
                || TUPLE_GET.tokens.contains(token) || TUPLE_SELECT.tokens.contains(token)
                || GET_ITEM.tokens.contains(token) || HAS_ITEM.tokens.contains(token);
    }

    /** Recognize call names that may also be used as field names. */
    public static boolean isCallOrField(String token) {
        return PRINT.tokens.contains(token) || isTupleCall(token) || COUNT.tokens.contains(token) || SHORTEST.tokens.contains(token)
                || LONGEST.tokens.contains(token) || WEIGHTED_MEAN.tokens.contains(token)
                || GROUP_BY.tokens.contains(token)
                || SUM_BY.tokens.contains(token) || MEAN_BY.tokens.contains(token)
                || MAX_BY.tokens.contains(token) || MIN_BY.tokens.contains(token)
                || DISTINCT_BY.tokens.contains(token) || COUNT_BY.tokens.contains(token);
    }

    private final List<String> tokens;

    OperationType(String... tokens) {
        this.tokens = List.of(tokens);
    }

    public List<String> getTokens() {
        return tokens;
    }

}