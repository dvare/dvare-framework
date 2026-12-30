package org.dvare.expression.operation.flow;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.literal.LiteralExpression;

import java.util.List;

/** Evaluate ordered test/result pairs without running unselected assignments. */
final class BranchEvaluator {
    private BranchEvaluator() {}

    @FunctionalInterface
    interface Match {
        boolean accepts(LiteralExpression<?> test) throws InterpretException;
    }

    /** Stop at the first matching test and use the fallback only when every test fails. */
    static LiteralExpression<?> evaluate(InstancesBinding data, List<Expression> pairs,
                                         Match match, Expression fallback) throws InterpretException {
        for (int i = 0; i + 1 < pairs.size(); i += 2) {
            if (match.accepts(pairs.get(i).interpret(data))) {
                return pairs.get(i + 1).interpret(data);
            }
        }
        return fallback.interpret(data);
    }
}
