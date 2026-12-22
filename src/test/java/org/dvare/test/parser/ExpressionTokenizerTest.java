package org.dvare.test.parser;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.rule.RuleBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.parser.ExpressionTokenizer;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class ExpressionTokenizerTest {
    private void assertTokens(String rule, String... expected) throws ExpressionParseException {
        assertArrayEquals(expected, ExpressionTokenizer.toToken(rule));
    }

    private Object evaluate(String rule) throws Exception {
        RuleConfiguration configuration = new RuleConfiguration();
        Expression expression = configuration.getParser().fromString(rule, new ContextsBinding());
        return configuration.getEvaluator().evaluate(new RuleBinding(expression), new InstancesBinding());
    }

    @Test
    void adjacentQuotedOperandsTerminate() {
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            assertTokens("'x'='x'", "'x'", "=", "'x'");
            assertEquals(true, evaluate("'x'='x'"));
        });
    }

    @Test
    void preservesQuotedSeparatorsAndWhitespace() throws Exception {
        assertEquals(false, evaluate("'a,b' = 'a b'"));
        assertEquals(false, evaluate("'a->b' = 'a b'"));
        assertEquals(false, evaluate("'a  b' = 'a b'"));
        assertTokens("' /*note*/\t,->() '", "' /*note*/\t,->() '");
    }

    @Test
    void preservesEscapedQuotes() throws Exception {
        assertTokens("name='O\\'Brien' and true", "name", "=", "'O\\'Brien'", "and", "true");
    }

    @Test
    void scansLongOperatorChainsWithoutRecursion() throws Exception {
        assertEquals(20001, ExpressionTokenizer.toToken("1+".repeat(10000) + "1").length);
    }

    @Test
    void continuesAfterMultiwordLiteral() throws Exception {
        assertTokens("name='John Doe' and false", "name", "=", "'John Doe'", "and", "false");
    }

    @Test
    void skipsOnlyTheComment() throws Exception {
        assertEquals(false, evaluate("1 = 1 /*note*/ and false"));
        assertTokens("1/*first*//* second\nline */+2", "1", "+", "2");
    }

    @Test
    void rejectsUnterminatedInput() {
        assertThrows(ExpressionParseException.class, () -> ExpressionTokenizer.toToken("1 = 1 /* unfinished"));
        assertThrows(ExpressionParseException.class, () -> ExpressionTokenizer.toToken("name='unfinished"));
    }

    @Test
    void arithmeticWithoutSpaces() throws Exception {
        assertEquals(6, evaluate("2*3"));
        assertEquals(3, evaluate("6/2"));
        assertEquals(2, evaluate("4-2"));
        assertEquals(8, evaluate("2^3"));
        assertTokens("-3*-2.5", "-3", "*", "-2.5");
        assertTokens("x gt -2", "x", "gt", "-2");
        assertTokens("[-1,-2]", "[", "-1", "-2", "]");
    }

    @Test
    void matchesLongerOperatorsFirst() throws Exception {
        assertTokens("a:=b->size()>=2&&c<>d||e!=f=>g<=h",
                "a", ":=", "b", "size", "(", ")", ">=", "2", "&&", "c", "<>", "d",
                "||", "e", "!=", "f", "=>", "g", "<=", "h");
    }

    @Test
    void preservesDateAndRegexSyntax() throws Exception {
        assertTokens("date(12/05/2016,dd/MM/yyyy)=2016-05-12",
                "date", "(", "12/05/2016", "dd/MM/yyyy", ")", "=", "2016-05-12");
        assertTokens("code={[}]+}", "code", "=", "{[}]+}");
        assertTokens("code={^[A-Z]{2,4}.*$}", "code", "=", "{^[A-Z]{2,4}.*$}");
    }
}
