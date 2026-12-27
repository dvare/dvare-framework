package org.dvare.expression.operation;

import org.dvare.binding.data.DataRow;
import org.dvare.binding.data.InstancesBinding;
import org.dvare.binding.model.ContextsBinding;
import org.dvare.exceptions.interpreter.InterpretException;
import org.dvare.expression.literal.ListLiteral;
import org.dvare.expression.literal.LiteralExpression;
import org.dvare.expression.operation.list.ValuesOperation;
import org.dvare.expression.veriable.ListVariable;
import org.dvare.parser.ExpressionParser;
import org.dvare.util.Tuple;
import org.dvare.binding.model.TypeBinding;
import org.dvare.exceptions.parser.ExpressionParseException;
import org.dvare.expression.Expression;
import org.dvare.expression.ExpressionVisitor;
import org.dvare.expression.NamedExpression;
import org.dvare.expression.datatype.DataType;
import org.dvare.expression.veriable.VariableExpression;
import org.dvare.expression.veriable.VariableType;
import org.dvare.util.TypeFinder;

import java.util.HashMap;
import java.util.List;
import java.util.Stack;

public class IterationOperationExpression extends OperationExpression {

    protected Expression referenceContext;
    protected NamedExpression derivedContext;
    private DataType elementType;

    public DataType getElementType() {
        return elementType;
    }

    public void setElementType(DataType elementType) {
        this.elementType = elementType;
    }

    public IterationOperationExpression(OperationType operationType) {
        super(operationType);
    }


    @Override
    public Integer parse(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        int start = pos + 1;
        boolean implicit = start + 1 < tokens.length && "|".equals(tokens[start + 1]);
        int alias = implicit ? start : start + 1;
        if (alias + 1 >= tokens.length || !"|".equals(tokens[alias + 1])) {
            throw new ExpressionParseException("Expected a row name followed by |").atToken(start);
        }
        String source = implicit ? "self" : tokens[start];
        String name = tokens[alias];
        ContextsBinding local = new ContextsBinding();
        contexts.getContexts().forEach((key, types) -> local.addContext(key, new TypeBinding(types)));
        if (contexts.getContext(source) != null) {
            referenceContext = new NamedExpression(source);
            derivedContext = new NamedExpression(name);
            local.addContext(name, new TypeBinding(contexts.getContext(source)));
        } else {
            bindVariable(source, name, local, start);
        }
        int end = findNextExpression(tokens, alias + 2, stack, local);
        leftOperand = stack.pop();
        stack.push(this);
        return end;
    }

    /** Bind a list element, for example a named row from tmp.orders. */
    private void bindVariable(String source, String declaration, ContextsBinding local, int start)
            throws ExpressionParseException {
        TokenType token = findDataObject(source, local);
        if (token.type == null) {
            throw new ExpressionParseException("Unknown iteration source " + source).atToken(start);
        }
        TypeBinding binding = local.getContext(token.type);
        DataType type = TypeFinder.findType(token.token, binding);
        referenceContext = VariableType.getVariableExpression(token.token, type, token.type);
        String[] parts = declaration.split(":", 2);
        derivedContext = new NamedExpression(parts[0]);
        if (type == DataType.TupleListType && parts.length == 1) {
            TypeBinding fields = new TypeBinding();
            binding.getTupleFields(token.token).forEach(fields::addTypes);
            local.addContext(parts[0], fields);
            return;
        }
        if (parts.length != 2) {
            throw new ExpressionParseException("Expected name:ElementType").atToken(start + 1);
        }
        elementType = DataType.valueOf(parts[1]);
        TokenType item = itemBinding();
        TypeBinding types = local.getContexts().computeIfAbsent(item.type, key -> new TypeBinding());
        types.addTypes(item.token, elementType);
        types.setTupleFields(item.token, binding.getTupleFields(token.token));
    }

    private TokenType itemBinding() {
        TokenType item = buildTokenType(derivedContext.getName());
        if (!derivedContext.getName().contains(".")) {
            item.type = ((VariableExpression<?>) referenceContext).getName();
        }
        return item;
    }

    @Override
    public Integer findNextExpression(String[] tokens, int pos, Stack<Expression> stack, ContextsBinding contexts)
            throws ExpressionParseException {
        int depth = 0;
        for (int index = pos; index < tokens.length; index++) {
            String token = tokens[index];
            if (OperationType.FORALL.getTokens().contains(token) || OperationType.FOREACH.getTokens().contains(token)) {
                depth++;
            } else if (OperationType.END_FORALL.getTokens().contains(token)
                    || OperationType.END_FOREACH.getTokens().contains(token)) {
                if (depth == 0) {
                    stack.push(new ExpressionParser(configurationRegistry).parseArgument(tokens, pos, index, contexts));
                    return index;
                }
                depth--;
            }
        }
        throw new ExpressionParseException("Missing iteration terminator").atToken(tokens.length);
    }

    /** Read complete rows, including pair, triple and tuple list elements. */
    protected List<?> items(InstancesBinding instances) throws InterpretException {
        if (referenceContext instanceof NamedExpression source) {
            Object value = instances.getInstance(source.getName());
            return value instanceof List<?> rows ? rows : null;
        }
        if (referenceContext instanceof ListVariable list) {
            return list.interpret(instances) instanceof ListLiteral values ? values.getValue() : null;
        }
        ValuesOperation values = new ValuesOperation();
        values.setLeftOperand(referenceContext);
        return values.interpret(instances) instanceof ListLiteral result ? result.getValue() : null;
    }

    /** Keep the row alias local even on early return or a failed evaluation. */
    protected LiteralExpression<?> evaluateItem(InstancesBinding outer, Object value) throws InterpretException {
        InstancesBinding local = new InstancesBinding(new HashMap<>(outer.getInstances()));
        if (elementType == null) {
            local.addInstance(derivedContext.getName(), value instanceof Tuple tuple ? new DataRow(tuple.fields()) : value);
        } else {
            TokenType item = itemBinding();
            Object existing = outer.getInstance(item.type);
            DataRow row = existing instanceof DataRow data ? new DataRow(data) : new DataRow();
            row.addData(item.token, value);
            local.addInstance(item.type, row);
        }
        return leftOperand.interpret(local);
    }

    @Override
    public <T> T accept(ExpressionVisitor<T> v) {
        return v.visit(this);
    }

    public Expression getReferenceContext() {
        return referenceContext;
    }

    public void setReferenceContext(Expression referenceContext) {
        this.referenceContext = referenceContext;
    }

    public NamedExpression getDerivedContext() {
        return derivedContext;
    }

    public void setDerivedContext(NamedExpression derivedContext) {
        this.derivedContext = derivedContext;
    }

    /** Preserve the loop header and terminator, e.g. {@code allMatch self row | true endAllMatch}. */
    @Override
    public String toString() {
        String type = elementType == null ? "" : ":" + elementType;
        OperationType end = operationType == OperationType.FORALL ? OperationType.END_FORALL : OperationType.END_FOREACH;
        return getSymbols().get(0) + " " + referenceContext + " " + derivedContext + type
                + " | " + leftOperand + " " + end.getTokens().get(0);
    }
}
