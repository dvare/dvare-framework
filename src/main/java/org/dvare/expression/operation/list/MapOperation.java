package org.dvare.expression.operation.list;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataTypeExpression;
import org.dvare.expression.datatype.ListType;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.literal.NullLiteral;
import org.dvare.expression.operation.OperationType;
import org.dvare.util.DataTypeMapping;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Muhammad Hammad
 * @since 2016-06-30
 */
@Operation(type = OperationType.MAP)
public class MapOperation extends RowOperation {
    public MapOperation() {
        super(OperationType.MAP);
    }

    Expression mapper() {
        return rightOperand.get(0);
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        List<?> values = extractValues(instances, leftOperand);
        if (values == null) {
            return new NullLiteral<>();
        }
        Evaluation mapping = evaluator(instances);
        Class<? extends DataTypeExpression> type = resultType == null
                ? ListType.class : DataTypeMapping.getDataTypeClass(resultType);
        List<Object> results = new ArrayList<>(values.size());
        for (Object value : values) {
            LiteralExpression<?> result = mapping.evaluate(value);
            if (!(result instanceof NullLiteral)) {
                type = result.getType();
            }
            results.add(result.getValue());
        }
        return new ListLiteral(results, type);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
