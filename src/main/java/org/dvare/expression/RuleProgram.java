package org.dvare.expression;

import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.LiteralExpression;

import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

/** A compiled rule with private typed functions. */
public final class RuleProgram extends Expression {
    public record Parameter(String name, DataType type) {}
    public record Definition(String name, List<Parameter> parameters, Expression body) {}

    private final List<Definition> declarations;
    private final Expression result;

    public RuleProgram(List<Definition> declarations, Expression result) {
        this.declarations = List.copyOf(declarations);
        this.result = result;
    }

    public Expression result() {
        return result;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        return result.interpret(new InstancesBinding(new HashMap<>(instances.getInstances())));
    }

    public RuleProgram copy(ExpressionVisitor<Expression> visitor) {
        return new RuleProgram(declarations, result.accept(visitor));
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        for (Definition definition : declarations) {
            String params = definition.parameters().stream().map(p -> p.name() + ":" + p.type())
                    .collect(Collectors.joining(", "));
            text.append("FUNCTION ").append(definition.name()).append("(").append(params).append(") ")
                    .append(definition.body()).append(" ENDFUNCTION ");
        }
        return text.append(result).toString();
    }
}
