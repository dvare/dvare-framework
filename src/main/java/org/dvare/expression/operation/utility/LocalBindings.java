package org.dvare.expression.operation.utility;

import org.dvare.annotations.Operation;
import org.dvare.binding.data.DataRow;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.binding.model.TypeBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.BooleanExpression;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.ChainOperationExpression;
import org.dvare.expression.operation.ListLiteralOperationExpression;
import org.dvare.expression.operation.OperationType;
import org.dvare.expression.operation.list.TupleSchema;
import org.dvare.parser.ExpressionParser;
import org.dvare.util.DataTypeMapping;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Stack;

@Operation(type = OperationType.LOCAL_BINDINGS)
public class LocalBindings extends ChainOperationExpression {
    private final List<String> declarations = new ArrayList<>();

    public LocalBindings() {
        super(OperationType.LOCAL_BINDINGS);
    }

    /** Parse LET name := value declarations before the final RETURN expression. */
    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        if (pos != 0 || contexts.getContext("local") != null) {
            throw new ExpressionParseException("LET requires a fresh local scope").atToken(pos);
        }
        ContextsBinding scope = new ContextsBinding();
        contexts.getContexts().forEach((key, types) -> scope.addContext(key, new TypeBinding(types)));
        TypeBinding locals = new TypeBinding();
        scope.addContext("local", locals);
        ExpressionParser parser = new ExpressionParser(configurationRegistry);
        while (pos < tokens.length && "LET".equals(tokens[pos])) {
            if (pos + 2 >= tokens.length || !":=".equals(tokens[pos + 2])) {
                throw new ExpressionParseException("Expected LET name := value").atToken(pos + 1);
            }
            String declaration = tokens[pos + 1];
            String name = declaration.split(":", 2)[0];
            if (!name.matches("[A-Za-z_][A-Za-z_0-9]*") || findDataObject(name, scope).type != null
                    || configurationRegistry.isOperationSymbol(name) || "RETURN".equals(name)) {
                throw new ExpressionParseException("Invalid or duplicate local " + name).atToken(pos + 1);
            }
            int start = pos + 3;
            int end = start;
            while (end < tokens.length && !"LET".equals(tokens[end]) && !"RETURN".equals(tokens[end])) {
                end++;
            }
            int limit = end > start && ";".equals(tokens[end - 1]) ? end - 1 : end;
            Expression value = parser.parseArgument(tokens, start, limit, scope);
            locals.addTypes(name, bindingType(declaration, value, scope, pos + 1));
            declarations.add(declaration);
            rightOperand.add(value);
            pos = end;
        }
        if (pos == tokens.length || !"RETURN".equals(tokens[pos])) {
            throw new ExpressionParseException("Expected RETURN").atToken(pos);
        }
        leftOperand = parser.parseArgument(tokens, pos + 1, tokens.length, scope);
        stack.push(this);
        return tokens.length - 1;
    }

    /** Allow explicit types such as total:IntegerType for expressions with unknown result types. */
    private DataType bindingType(String declaration, Expression value, ContextsBinding scope, int position)
            throws ExpressionParseException {
        int colon = declaration.indexOf(':');
        if (colon >= 0) {
            try {
                return DataType.valueOf(declaration.substring(colon + 1));
            } catch (IllegalArgumentException error) {
                throw new ExpressionParseException("Invalid local type").atToken(position);
            }
        }
        if (value instanceof BooleanExpression) {
            return DataType.BooleanType;
        }
        DataType type = infer(value, scope);
        if (type == null || type == DataType.NullType) {
            throw new ExpressionParseException("Specify a type for " + declaration).atToken(position);
        }
        return value instanceof ListLiteralOperationExpression ? DataTypeMapping.getDataTypeListDataType(type) : type;
    }

    /** Infer calculations including grouped subtotals such as (total - discount) * rate. */
    private DataType infer(Expression value, ContextsBinding scope) {
        if (value instanceof LeftPriority group) {
            return infer(group.getLeftOperand(), scope);
        }
        if (value instanceof org.dvare.expression.operation.ArithmeticOperationExpression calculation) {
            return infer(calculation.getLeftOperand(), scope);
        }
        return TupleSchema.inferredType(value, scope);
    }

    /** Evaluate each initializer once in a private row for this invocation. */
    @Override
    public LiteralExpression<?> interpret(InstancesBinding instances) throws InterpretException {
        InstancesBinding scope = new InstancesBinding(new HashMap<>(instances.getInstances()));
        DataRow locals = new DataRow();
        scope.addInstance("local", locals);
        for (int i = 0; i < declarations.size(); i++) {
            String name = declarations.get(i).split(":", 2)[0];
            locals.addData(name, rightOperand.get(i).interpret(scope).getValue());
        }
        return leftOperand.interpret(scope);
    }

    /** Copy declaration names alongside the visitor's transformed expressions. */
    public void copyDeclarations(LocalBindings source) {
        declarations.addAll(source.declarations);
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < declarations.size(); i++) {
            text.append("LET ").append(declarations.get(i)).append(" := ").append(rightOperand.get(i)).append(" ");
        }
        return text.append("RETURN ").append(leftOperand).toString();
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> visitor) {
        return visitor.visit(this);
    }
}
