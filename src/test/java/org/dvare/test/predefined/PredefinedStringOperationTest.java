package org.dvare.test.predefined;


import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.evaluator.RuleEvaluator;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.parser.ExpressionParser;
import org.dvare.test.dataobjects.ArithmeticOperation;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class PredefinedStringOperationTest {

    public record Label(String text, String extra) {}

    @Test
    void returnsNullWhenAppendingOrPrependingLiteralNull() throws ExpressionParseException, InterpretException {
        RuleConfiguration rules = new RuleConfiguration();
        Label label = new Label("A", "B");
        Assertions.assertNull(rules.evaluate("text -> append(null)", label));
        Assertions.assertNull(rules.evaluate("text -> prepend(null)", label));
    }

    @Test
    void reusesAppendAndPrependWithNullableFields() throws ExpressionParseException, InterpretException {
        RuleConfiguration rules = new RuleConfiguration();
        RuleEvaluator evaluator = rules.getEvaluator();
        RuleBinding append = rules.compile("text -> append(extra)", Label.class);
        RuleBinding prepend = rules.compile("text -> prepend(extra)", Label.class);

        Label missing = new Label("A", null);
        Assertions.assertNull(evaluator.evaluate(append, missing));
        Assertions.assertNull(evaluator.evaluate(prepend, missing));

        Label populated = new Label("A", "B");
        Assertions.assertEquals("AB", evaluator.evaluate(append, populated));
        Assertions.assertEquals("BA", evaluator.evaluate(prepend, populated));

        Label empty = new Label("A", "");
        Assertions.assertEquals("A", evaluator.evaluate(append, empty));
        Assertions.assertEquals("A", evaluator.evaluate(prepend, empty));

        Label noText = new Label(null, "B");
        Assertions.assertNull(evaluator.evaluate(append, noText));
        Assertions.assertNull(evaluator.evaluate(prepend, noText));
    }

    @Test
    public void checksContainsAfterPrependingAndAppending() throws ExpressionParseException, InterpretException {

        RuleConfiguration factory = new RuleConfiguration();

        String expr = "Variable5->prepend('dvare')->append('Test')->contains('framework')";

        Expression expression = factory.getParser().fromString(expr, ArithmeticOperation.class);

        RuleBinding rule = new RuleBinding(expression);

        ArithmeticOperation ArithmeticOperation = new ArithmeticOperation();
        ArithmeticOperation.setVariable5("framework");

        RuleEvaluator evaluator = factory.getEvaluator();
        boolean result = (Boolean) evaluator.evaluate(rule, ArithmeticOperation);
        Assertions.assertTrue(result);
    }


    @Test
    public void preservesNullWhenPrepending() throws ExpressionParseException, InterpretException {

        RuleConfiguration factory = new RuleConfiguration();

        String expr = "Variable5->prepend('dvare') = null";

        Expression expression = factory.getParser().fromString(expr, ArithmeticOperation.class);

        RuleBinding rule = new RuleBinding(expression);

        ArithmeticOperation ArithmeticOperation = new ArithmeticOperation();
        ArithmeticOperation.setVariable5(null);

        RuleEvaluator evaluator = factory.getEvaluator();
        boolean result = (Boolean) evaluator.evaluate(rule, ArithmeticOperation);
        Assertions.assertTrue(result);
    }

    @Test
    public void excludesMultipleSubstringRanges() throws ExpressionParseException, InterpretException {

        RuleConfiguration factory = new RuleConfiguration();

        String exp = "not self.Variable5->substring(2,2)->toInteger() " +
                "between [80,90] and not self.Variable5->substring(2,2)->toInteger() " +
                "between [40,50] and  not self.Variable5->substring(2,2)->toInteger() between [30,40]";


        TypeBinding typeBinding = ExpressionParser.translate(ArithmeticOperation.class);
        ContextsBinding contexts = new ContextsBinding();
        contexts.addContext("self", typeBinding);

        Expression expression = factory.getParser().fromString(exp, contexts);
        RuleBinding rule = new RuleBinding(expression);


        ArithmeticOperation arithmeticOperation = new ArithmeticOperation();
        arithmeticOperation.setVariable5("D74F");


        InstancesBinding instancesBinding = new InstancesBinding();
        instancesBinding.addInstance("self", arithmeticOperation);

        RuleEvaluator evaluator = factory.getEvaluator();
        boolean result = (Boolean) evaluator.evaluate(rule, instancesBinding);
        Assertions.assertTrue(result);

    }

    @Test
    public void trimsSurroundingWhitespace() throws ExpressionParseException, InterpretException {


        RuleConfiguration factory = new RuleConfiguration();

        String expr = "Variable5 -> trim() = 'dvare'";
        Expression expression = factory.getParser().fromString(expr, ArithmeticOperation.class);

        RuleBinding rule = new RuleBinding(expression);

        ArithmeticOperation ArithmeticOperation = new ArithmeticOperation();
        ArithmeticOperation.setVariable5("dvare ");

        RuleEvaluator evaluator = factory.getEvaluator();
        boolean result = (Boolean) evaluator.evaluate(rule, ArithmeticOperation);
        Assertions.assertTrue(result);
    }

    @Test
    public void trimmedNullDoesNotEqualNonEmptyString() throws ExpressionParseException, InterpretException {


        RuleConfiguration factory = new RuleConfiguration();

        String expr = "Variable5 -> trim() = 'dvare'";
        Expression expression = factory.getParser().fromString(expr, ArithmeticOperation.class);

        RuleBinding rule = new RuleBinding(expression);

        ArithmeticOperation ArithmeticOperation = new ArithmeticOperation();
        ArithmeticOperation.setVariable5(null);

        RuleEvaluator evaluator = factory.getEvaluator();
        boolean result = (Boolean) evaluator.evaluate(rule, ArithmeticOperation);
        Assertions.assertFalse(result);
    }
}
