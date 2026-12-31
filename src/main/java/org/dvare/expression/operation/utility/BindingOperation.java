package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BooleanExpression;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.NamedExpression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.ArithmeticOperationExpression;
import org.dvare.expression.operation.ListLiteralOperationExpression;
import org.dvare.expression.operation.OperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.list.TupleSchema;
import org.dvare.expression.veriable.ListVariable;
import org.dvare.expression.veriable.VariableExpression;
import org.dvare.expression.veriable.VariableType;
import org.dvare.util.DataTypeMapping;

import java.util.Stack;

/** Both def and let declare variables or bind collection items. */
@Operation(type = OperationType.BINDING)
public class BindingOperation extends OperationExpression {
    public static final String LOCALS = "$locals";

    public BindingOperation() {
        super(OperationType.BINDING);
    }

    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        return findNextExpression(tokens, pos + 1, stack, contexts);
    }

    /** Defer the type of a declaration such as def total := units * 10 until assignment parsing. */
    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        String[] parts = tokens[pos].split(":", 2);
        String name = parts[0];
        boolean assigned = pos + 1 < tokens.length && OperationType.ASSIGN.getTokens().contains(tokens[pos + 1]);
        if (!name.matches("[a-zA-Z_][a-zA-Z_0-9]*([.][a-zA-Z_][a-zA-Z_0-9]*)?")) {
            throw new ExpressionParseException("Invalid binding name " + name).atToken(pos);
        }
        if (assigned && (configurationRegistry.isOperationSymbol(name) || "true".equalsIgnoreCase(name)
                || "false".equalsIgnoreCase(name) || "null".equalsIgnoreCase(name))) {
            throw new ExpressionParseException("Reserved binding name " + name).atToken(pos);
        }
        if (assigned && findDataObject(name, contexts).type != null) {
            throw new ExpressionParseException("Duplicate binding " + name).atToken(pos);
        }
        if (parts.length == 2) {
            declare(name, DataType.valueOf(parts[1]), assigned, contexts);
        } else if (assigned) {
            leftOperand = new NamedExpression(name);
        } else {
            throw new ExpressionParseException("Expected a type or initializer for " + name).atToken(pos);
        }
        stack.push(this);
        return pos;
    }

    /** Keep explicit contexts such as tmp.rows separate from unqualified local variables. */
    private void declare(String name, DataType type, boolean assigned, ContextsBinding contexts)
            throws ExpressionParseException {
        TokenType target = buildTokenType(name);
        if (!name.contains(".")) {
            target.type = assigned ? LOCALS : "tmp";
        }
        TypeBinding types = contexts.getContexts().computeIfAbsent(target.type, key -> new TypeBinding());
        types.addTypes(target.token, type);
        leftOperand = VariableType.getVariableExpression(target.token, type, target.type);
    }

    /** Register the inferred type before the parser reads the next statement. */
    public void resolveType(Expression value, ContextsBinding contexts) throws ExpressionParseException {
        if (leftOperand instanceof NamedExpression pending) {
            DataType type = infer(value, contexts);
            if (type == null || type == DataType.NullType) {
                throw new ExpressionParseException("Specify a type for " + pending.getName());
            }
            declare(pending.getName(), type, true, contexts);
        }
    }

    /** Distinguish a list from its element type and unwrap grouped arithmetic. */
    private DataType infer(Expression value, ContextsBinding contexts) {
        if (value instanceof PrintOperation print) {
            return infer(print.getLeftOperand(), contexts);
        }
        if (value instanceof LeftPriority group) {
            return infer(group.getLeftOperand(), contexts);
        }
        if (value instanceof ArithmeticOperationExpression arithmetic) {
            return infer(arithmetic.getLeftOperand(), contexts);
        }
        if (value instanceof BooleanExpression) {
            return DataType.BooleanType;
        }
        if (value instanceof org.dvare.expression.operation.list.IntegerRange) {
            return DataType.IntegerListType;
        }
        if (value instanceof ListVariable list) {
            return toDataType(list.getListType());
        }
        DataType type = TupleSchema.inferredType(value, contexts);
        return type != null && value instanceof ListLiteralOperationExpression
                ? DataTypeMapping.getDataTypeListDataType(type) : type;
    }

    /** Return the variable used by the list item evaluator. */
    public VariableExpression<?> getVariableExpression() {
        return (VariableExpression<?>) leftOperand;
    }

    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        return leftOperand.interpret(instances);
    }

    @Override
    public String toString() {
        VariableExpression<?> variable = getVariableExpression();
        DataType type = variable instanceof ListVariable list
                ? toDataType(list.getListType()) : toDataType(variable.getType());
        return "def " + variable + ":" + type;
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
