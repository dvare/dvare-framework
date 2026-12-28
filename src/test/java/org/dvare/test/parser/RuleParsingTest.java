package org.dvare.test.parser;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.function.FunctionBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.datatype.IntegerType;
import org.dvare.test.dataobjects.ListTestModel;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

public class RuleParsingTest {
    private final RuleConfiguration config = new RuleConfiguration();
    private final ContextsBinding types = new ContextsBinding();

    RuleParsingTest() {
        types.addContext("self", ListTestModel.class);
    }

    /** Check the original source offset, including skipped comments and whitespace. */
    private void failsAt(String rule, int position) {
        assertThatThrownBy(() -> config.getParser().fromString(rule, types))
                .as("compiling rule %s", rule)
                .isInstanceOfSatisfying(ExpressionParseException.class, error -> {
                    assertThat(error.getPosition()).as(error.getMessage()).isEqualTo(position);
                    assertThat(error).hasMessageContaining("position " + position);
                });
    }

    @Test
    void reportsInvalidTokenPositions() {
        failsAt("true false", 5);
        failsAt("true and (1 = 1 garbage)", 16);
        failsAt("function()", 9);
        failsAt("1 = 1 garbage", 6);
        failsAt(" 1 = 1 and (2 = bogus)", 16);
        failsAt("1 = 1 and x = 2", 10);
        failsAt("true and false garbage", 15);
        failsAt("IF true ENDIF", 8);
        failsAt("1 = 1 /*", 6);
        failsAt("  Variable1 = 'bad", 14);
        String rule = "  1 = 1 /* 1 */ and\n  1 = ]";
        failsAt(rule, rule.indexOf(']'));
    }

    @Test
    void reportsMissingTokensAtEndOfInput() {
        for (String rule : List.of("1 = 1 and   ", "1 +", "(1 = 1", "IF true THEN 1", "Variable1 ->")) {
            failsAt(rule, rule.length());
        }
    }

    /** Evaluate both versions against fresh data, e.g. a rule that declares tmp.qty. */
    private void roundTrip(String rule, Object expected) throws Exception {
        Expression original = config.getParser().fromString(rule, types);
        Expression printed = config.getParser().fromString(original.toString(), types);
        for (Expression expression : List.of(original, printed)) {
            ListTestModel row = new ListTestModel();
            row.setVariable1("ABC");
            row.setVariable2(2);
            InstancesBinding data = new InstancesBinding();
            data.addInstance("self", expression instanceof org.dvare.expression.operation.IterationOperationExpression ? List.of(row) : row);
            assertEquals(expected, config.getEvaluator().evaluate(new RuleBinding(expression), data), rule);
        }
    }

    @Test
    void printsExecutableRules() throws Exception {
        roundTrip("true", true);
        roundTrip("true and false or true", true);
        roundTrip("true and (false or true)", true);
        roundTrip("1 + (2 * 3)", 7);
        roundTrip("IF false THEN 1 ELSE IF true THEN 2 ELSE 3 ENDIF", 2);
        roundTrip("def tmp.qty:IntegerType := 4 ; tmp.qty + 1", 5);
        roundTrip("invoke(Variable1#substring, 0, 2)", "AB");
        roundTrip("insideComb([1,2], [1,2,3])", true);
        roundTrip("combExists([1,2], [1])", true);
        roundTrip("insideExistsComb([1,2], [2,1])", true);
        roundTrip("collect(row | row.Variable2 * 2)", List.of(4));
        roundTrip("allMatch(self, row | row.Variable2 > 0)", true);
        roundTrip("(date(12-05-2016, dd-MM-yyyy) - date(12-05-1990, dd-MM-yyyy)) = date(01-01-0026, dd-MM-yyyy)", true);
        roundTrip("dateTime(12-05-2016-15:30:00, dd-MM-yyyy-HH:mm:ss)", LocalDateTime.of(2016, 5, 12, 15, 30));
    }

    @Test
    void respectsOperatorPrecedenceAndExplicitGrouping() throws Exception {
        roundTrip("1 + 2 * 3", 7);
        roundTrip("(1 + 2) * 3", 9);
        roundTrip("8 / 2 * 2", 8);
        roundTrip("2 ^ 3 ^ 2", 512);
        roundTrip("5 = 1 + 2 * 2", true);
        roundTrip("true or false and false", true);
        roundTrip("(true or false) and false", false);
        roundTrip("not 1 = 2 and false", false);
        roundTrip("IF 1 + 2 * 3 = 7 THEN 10 ELSE 20 ENDIF", 10);
    }

    @Test
    void retainsBoundFunctionInstance() throws Exception {
        Offset offset = new Offset(3);
        FunctionBinding binding = new FunctionBinding("addOffset", offset, IntegerType.class);
        binding.setParameters(List.of(DataType.IntegerType));
        assertSame(offset, binding.copy().getFunctionInstance());
        config.registerFunction(binding);
        roundTrip("function(addOffset, 2)", 5);
    }

    public static class Offset {
        private final int amount;

        Offset(int amount) {
            this.amount = amount;
        }

        /** Example bound function that adds the configured amount to its argument. */
        public Integer addOffset(Integer value) {
            return value + amount;
        }
    }
}
