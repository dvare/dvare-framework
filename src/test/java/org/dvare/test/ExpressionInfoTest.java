package org.dvare.test;

import org.dvare.config.RuleConfiguration;
import org.dvare.expression.Expression;
import org.junit.jupiter.api.Test;

import org.dvare.expression.ExpressionInfo;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.datatype.DataType;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ExpressionInfoTest {
    private final RuleConfiguration rules = new RuleConfiguration();
    public record Order(String code, Integer units) {}
    @Test
    void reportsInputsAndOperationsWithoutEvaluation() throws Exception {
        Expression parsed = rules.compile("units * 2 + units", Order.class).getExpression();
        assertEquals(Set.of("units"), parsed.getVariables());
        assertEquals(Set.of(OperationType.ADD, OperationType.MUL), parsed.getOperations());
        assertTrue(parsed.getFunctions().isEmpty());
        assertEquals(DataType.IntegerType, parsed.getReturnType());
        assertThrows(UnsupportedOperationException.class, () -> parsed.getVariables().add("other"));
    }

    @Test
    void inspectsBothBranchesAndFunctionArguments() throws Exception {
        Expression parsed = rules.compile("FUNCTION twice(n:IntegerType) n * 2 ENDFUNCTION "
                + "IF code = 'A' THEN twice(units) ELSE 1 / 0 ENDIF", Order.class).getExpression();
        ExpressionInfo info = parsed.inspect();
        assertEquals(Set.of("code", "units"), info.variables());
        assertEquals(Set.of("twice"), info.functions());
        assertTrue(info.operations().containsAll(Set.of(OperationType.IF, OperationType.EQUAL,
                OperationType.FUNCTION, OperationType.MUL, OperationType.DIVIDE)));
        assertEquals(DataType.IntegerType, info.returnType());
    }

    @Test
    void inspectsListsVariablesAndJavaMethods() throws Exception {
        Expression list = rules.compile("[1,2,3] -> reverse()", Order.class).getExpression();
        assertEquals(DataType.IntegerListType, list.getReturnType());
        Expression javaCall = rules.compile("invoke(code#substring, 0, 1)", Order.class).getExpression();
        assertEquals(Set.of("substring"), javaCall.getFunctions());
        assertEquals(Set.of("code"), javaCall.getVariables());
        assertEquals(DataType.StringType, rules.compile("coalesce(null, 'fallback')", Order.class)
                .getExpression().getReturnType());
        assertEquals(DataType.IntegerListType, rules.compile("TupleList(code, units) -> select(units)", Order.class)
                .getExpression().getReturnType());
        assertEquals(DataType.BooleanType, rules.compile("units > 1", Order.class).getExpression().getReturnType());
        assertEquals(DataType.StringType, rules.compile("def label := code; label -> trim()", Order.class)
                .getExpression().getReturnType());
    }
}
