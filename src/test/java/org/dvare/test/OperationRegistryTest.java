package org.dvare.test;

import org.dvare.binding.model.ContextsBinding;
import org.dvare.config.RuleConfiguration;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.literal.IntegerLiteral;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;
import org.junit.jupiter.api.Test;

import java.util.Stack;

import static org.junit.jupiter.api.Assertions.*;

class OperationRegistryTest {
    private final RuleConfiguration config = new RuleConfiguration();

    @Test
    void resolvesEveryAliasToItsDeclaredOperation() {
        for (OperationType type : OperationType.values()) {
            for (String alias : type.getTokens()) {
                OperationExpression operation = config.getConfigurationRegistry().getOperation(alias);
                assertNotNull(operation, alias);
                assertEquals(type, operation.getOperationType(), alias);
            }
        }
    }

    @Test
    void closingDelimitersLeavePositionAndOperandStackUnchanged() throws ExpressionParseException {
        for (String delimiter : new String[]{"]", ")"}) {
            OperationExpression operation = config.getConfigurationRegistry().getOperation(delimiter);
            Stack<Expression> stack = new Stack<>();
            IntegerLiteral item = new IntegerLiteral(42);
            stack.push(item);
            String[] tokens = {"42", delimiter};
            assertEquals(1, operation.parseAt(tokens, 1, stack, new ContextsBinding()), delimiter);
            assertEquals(1, stack.size());
            assertSame(item, stack.peek());
        }
    }
}
