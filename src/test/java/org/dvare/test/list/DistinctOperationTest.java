package org.dvare.test.list;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.evaluator.RuleEvaluator;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BaseExpressionVisitor;
import org.dvare.expression.Expression;
import org.dvare.parser.ExpressionParser;
import org.dvare.test.dataobjects.ListTestModel;
import org.junit.jupiter.api.Test;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DistinctOperationTest {

    private void assertDistinctValues(List<String> input, List<String> expected) throws ExpressionParseException, InterpretException {
        RuleConfiguration factory = new RuleConfiguration();

        String rule = "Variable1->distinct()";

        TypeBinding typeBinding = ExpressionParser.translate(ListTestModel.class);
        ContextsBinding contexts = new ContextsBinding();
        contexts.addContext("self", typeBinding);


        Expression expression = factory.getParser().fromString(rule, contexts);

        RuleBinding ruleBinding = new RuleBinding(expression);

        List<ListTestModel> dataSet = new ArrayList<ListTestModel>();

        for (String i : input) {
            ListTestModel v = new ListTestModel();
            v.setVariable1(i);
            dataSet.add(v);
        }

        InstancesBinding instancesBinding = new InstancesBinding();
        instancesBinding.addInstance("self", dataSet);

        RuleEvaluator evaluator = factory.getEvaluator();
        @SuppressWarnings("unchecked") List<String> result = (List<String>) evaluator.evaluate(ruleBinding, instancesBinding);

        assertEquals(expected.size(), result.size());
        Expression copy = expression.accept(new BaseExpressionVisitor());
        assertEquals(expected, evaluator.evaluate(new RuleBinding(copy), instancesBinding));

        for (int i = 0; i < expected.size(); i++) {
            String r = result.get(i);
            String e = expected.get(i);
            assertEquals(e, r);
        }
    }

    @Test
    public void removesDuplicatesInEncounterOrder() throws ExpressionParseException, InterpretException {
        List<Map.Entry<List<String>, List<String>>> params = List.of(
                new AbstractMap.SimpleImmutableEntry<>(
                        List.of("1", "1", "1", "1", "1"),
                        List.of("1")
                ),
                new AbstractMap.SimpleImmutableEntry<>(
                        List.of("1", "2", "3", "4", "5"),
                        List.of("1", "2", "3", "4", "5")
                ),
                new AbstractMap.SimpleImmutableEntry<>(
                        List.of("1", "1", "2", "2", "2", "3", "4", "4", "5"),
                        List.of("1", "2", "3", "4", "5")
                )
        );

        for (Map.Entry<List<String>, List<String>> p : params) {
            assertDistinctValues(p.getKey(), p.getValue());
        }
    }
}
