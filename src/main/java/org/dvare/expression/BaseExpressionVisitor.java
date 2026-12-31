package org.dvare.expression;

import org.dvare.expression.datatype.*;
import org.dvare.expression.literal.*;
import org.dvare.expression.operation.*;
import org.dvare.expression.operation.aggregation.*;
import org.dvare.expression.operation.arithmetic.*;
import org.dvare.expression.operation.flow.*;
import org.dvare.expression.operation.list.*;
import org.dvare.expression.operation.logical.And;
import org.dvare.expression.operation.logical.Implies;
import org.dvare.expression.operation.logical.Not;
import org.dvare.expression.operation.logical.OR;
import org.dvare.expression.operation.predefined.*;
import org.dvare.expression.operation.relational.*;
import org.dvare.expression.operation.utility.*;
import org.dvare.expression.veriable.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

public class BaseExpressionVisitor implements ExpressionVisitor<Expression> {
    @Override
    public Expression visit(RuleProgram source) {
        return source.copy(this);
    }

    @Override
    public Expression visit(RuleCall source) {
        return copyOperation(source, new RuleCall(source.definition()), this::setChainOperation);
    }

    @Override
    public Expression visit(FunctionExpression f) {
        Expression name = f.getName().accept(this);
        FunctionExpression copy = new FunctionExpression(name, f.getBinding());
        copy.setParameters(transformedList(f.getParameters()));
        return copy;
    }

    @Override
    public Expression visit(NamedExpression n) {
        return new NamedExpression(n.getName());
    }

    @Override
    public Expression visit(BooleanExpression b) {
        return new BooleanExpression(b.getName(), b.isValue());
    }

    @Override
    public Expression visit(BooleanListType bl) {
        return new BooleanListType();
    }

    @Override
    public Expression visit(BooleanType b) {
        return new BooleanType();
    }

    @Override
    public Expression visit(DateListType dl) {
        return new DateListType();
    }

    @Override
    public Expression visit(DateTimeListType dtl) {
        return new DateTimeListType();
    }

    @Override
    public Expression visit(ListType l) {
        return new ListType(l.getDataType());
    }

    @Override
    public Expression visit(DateTimeType dt) {
        return new DateTimeType();
    }

    @Override
    public Expression visit(DateType d) {
        return new DateType();
    }

    @Override
    public Expression visit(FloatListType fl) {
        return new FloatListType();
    }

    @Override
    public Expression visit(FloatType f) {
        return new FloatType();
    }

    @Override
    public Expression visit(IntegerListType il) {
        return new IntegerListType();
    }

    @Override
    public Expression visit(IntegerType i) {
        return new IntegerType();
    }

    @Override
    public Expression visit(NullType n) {
        return new NullType();
    }

    @Override
    public Expression visit(PairListType pl) {
        return new PairListType();
    }

    @Override
    public Expression visit(PairType p) {
        return new PairType();
    }

    @Override
    public Expression visit(RegexType r) {
        return new RegexType();
    }

    @Override
    public Expression visit(SimpleDateListType sdl) {
        return new SimpleDateListType();
    }

    @Override
    public Expression visit(SimpleDateType sd) {
        return new SimpleDateType();
    }

    @Override
    public Expression visit(StringListType sl) {
        return new StringListType();
    }

    @Override
    public Expression visit(StringType s) {
        return new StringType();
    }

    @Override
    public Expression visit(TripleListType tl) {
        return new TripleListType();
    }

    @Override
    public Expression visit(TripleType t) {
        return new TripleType();
    }

    @Override
    public Expression visit(BooleanLiteral b) {
        return new BooleanLiteral(b.getValue());
    }

    @Override
    public Expression visit(DateLiteral d) {
        return new DateLiteral(d.getValue());
    }

    @Override
    public Expression visit(DateTimeLiteral dt) {
        return new DateTimeLiteral(dt.getValue());
    }

    @Override
    public Expression visit(FloatLiteral f) {
        return new FloatLiteral(f.getValue());
    }

    @Override
    public Expression visit(IntegerLiteral i) {
        return new IntegerLiteral(i.getValue());
    }

    @Override
    public Expression visit(ListLiteral l) {
        return new ListLiteral(new ArrayList<>(l.getValue()), l.getType());
    }

    @Override
    public Expression visit(NullLiteral<?> n) {
        return new NullLiteral<>();
    }

    @Override
    public Expression visit(PairLiteral p) {
        return new PairLiteral(p.getValue());
    }

    @Override
    public Expression visit(RegexLiteral r) {
        return new RegexLiteral(r.getValue());
    }

    @Override
    public Expression visit(SimpleDateLiteral sd) {
        return new SimpleDateLiteral(sd.getValue());
    }

    @Override
    public Expression visit(StringLiteral s) {
        return new StringLiteral(s.getValue());
    }

    @Override
    public Expression visit(TripleLiteral t) {
        return new TripleLiteral(t.getValue());
    }

    @Override
    public Expression visit(BooleanVariable b) {
        return copyVariable(b, new BooleanVariable(b.getName(), b.getValue()));
    }

    @Override
    public Expression visit(DateTimeVariable dt) {
        return copyVariable(dt, new DateTimeVariable(dt.getName(), dt.getValue()));
    }

    @Override
    public Expression visit(DateVariable d) {
        return copyVariable(d, new DateVariable(d.getName(), d.getValue()));
    }

    @Override
    public Expression visit(FloatVariable f) {
        return copyVariable(f, new FloatVariable(f.getName(), f.getValue()));
    }

    @Override
    public Expression visit(IntegerVariable i) {
        return copyVariable(i, new IntegerVariable(i.getName(), i.getValue()));
    }

    @Override
    public Expression visit(ListVariable l) {
        ListVariable n = new ListVariable(l.getName(), l.getType());
        if (l.getValue() != null) {
            n.setValue(new ArrayList<>(l.getValue()));
        }
        return copyVariable(l, n);
    }

    @Override
    public Expression visit(PairVariable p) {
        return copyVariable(p, new PairVariable(p.getName(), p.getValue()));
    }

    @Override
    public Expression visit(RegexVariable r) {
        return copyVariable(r, new RegexVariable(r.getName(), r.getValue()));
    }

    @Override
    public Expression visit(SimpleDateVariable sd) {
        return copyVariable(sd, new SimpleDateVariable(sd.getName(), sd.getValue()));
    }

    @Override
    public Expression visit(StringVariable s) {
        return copyVariable(s, new StringVariable(s.getName(), s.getValue()));
    }

    @Override
    public Expression visit(TripleVariable t) {
        return copyVariable(t, new TripleVariable(t.getName(), t.getValue()));
    }

    @Override
    public Expression visit(AssignOperationExpression a) {
        return copyOperation(a, new AssignOperationExpression(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(CompositeOperationExpression c) {
        return new CompositeOperationExpression(transformedList(c.getExpressions()), c.hasLocalScope());
    }

    @Override
    public Expression visit(IterationOperationExpression i) {
        return copyOperation(i, new IterationOperationExpression(i.getOperationType()), this::setIterationOperation);
    }

    @Override
    public Expression visit(ListLiteralOperationENDExpression lle) {
        return copyOperation(lle, new ListLiteralOperationENDExpression(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(IntegerRange source) {
        return copyOperation(source, new IntegerRange(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(ListLiteralOperationExpression ll) {
        return copyOperation(ll, new ListLiteralOperationExpression(), this::setListLiteralOperation);
    }

    @Override
    public Expression visit(Maximum m) {
        return copyOperation(m, new Maximum(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Mean m) {
        return copyOperation(m, new Mean(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Median m) {
        return copyOperation(m, new Median(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Minimum m) {
        return copyOperation(m, new Minimum(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Count operation) {
        return copyOperation(operation, new Count(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Shortest operation) {
        return copyOperation(operation, new Shortest(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Longest operation) {
        return copyOperation(operation, new Longest(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(WeightedMean operation) {
        WeightedMean copy = copyOperation(operation, new WeightedMean(), this::setAggregationOperation);
        copy.copyFieldsFrom(operation);
        return copy;
    }

    @Override
    public Expression visit(FieldAggregate source) {
        return copyOperation(source, source.copy(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(GroupBy operation) {
        GroupBy copy = copyOperation(operation, new GroupBy(), this::setAggregationOperation);
        copy.copyFieldsFrom(operation);
        return copy;
    }

    @Override
    public Expression visit(Mode m) {
        return copyOperation(m, new Mode(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Sum s) {
        return copyOperation(s, new Sum(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Add a) {
        return copyOperation(a, new Add(), this::setArithmeticOperation);
    }

    @Override
    public Expression visit(Divide d) {
        return copyOperation(d, new Divide(), this::setArithmeticOperation);
    }

    @Override
    public Expression visit(Max m) {
        return copyOperation(m, new Max(), this::setArithmeticOperation);
    }

    @Override
    public Expression visit(Min m) {
        return copyOperation(m, new Min(), this::setArithmeticOperation);
    }

    @Override
    public Expression visit(Multiply m) {
        return copyOperation(m, new Multiply(), this::setArithmeticOperation);
    }

    @Override
    public Expression visit(Power p) {
        return copyOperation(p, new Power(), this::setArithmeticOperation);
    }

    @Override
    public Expression visit(Subtract s) {
        return copyOperation(s, new Subtract(), this::setArithmeticOperation);
    }

    @Override
    public Expression visit(ELSE e) {
        return copyOperation(e, new ELSE(), this::setConditionOperation);
    }

    @Override
    public Expression visit(ENDIF e) {
        return copyOperation(e, new ENDIF(), this::setConditionOperation);
    }

    @Override
    public Expression visit(CaseExpression source) {
        return copyOperation(source, new CaseExpression(), this::setChainOperation);
    }

    @Override
    public Expression visit(IF i) {
        return copyOperation(i, new IF(), this::setConditionOperation);
    }

    @Override
    public Expression visit(TernaryOperation t) {
        return copyOperation(t, new TernaryOperation(), this::setConditionOperation);
    }

    @Override
    public Expression visit(THEN t) {
        return copyOperation(t, new THEN(), this::setConditionOperation);
    }

    @Override
    public Expression visit(ContainsAll operation) {
        return copyOperation(operation, new ContainsAll(), this::setMatch);
    }

    @Override
    public Expression visit(ContainsAny operation) {
        return copyOperation(operation, new ContainsAny(), this::setMatch);
    }

    @Override
    public Expression visit(ContainsNone operation) {
        return copyOperation(operation, new ContainsNone(), this::setMatch);
    }

    @Override
    public Expression visit(TakeOperation operation) {
        return copyOperation(operation, new TakeOperation(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(SkipOperation operation) {
        return copyOperation(operation, new SkipOperation(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(DistinctOperation d) {
        return copyOperation(d, new DistinctOperation(), this::setLeftOperandNotNull);
    }

    @Override
    public Expression visit(JoinOperation join) {
        return copyOperation(join, new JoinOperation(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(FilterOperation f) {
        FilterOperation copy = copyOperation(f, new FilterOperation(), this::setAggregationOperation);
        copy.copyScopeFrom(f);
        return copy;
    }

    @Override
    public Expression visit(FindFirst source) {
        FindFirst copy = copyOperation(source, new FindFirst(), this::setAggregationOperation);
        copy.copyScopeFrom(source);
        return copy;
    }

    @Override
    public Expression visit(FindLast source) {
        FindLast copy = copyOperation(source, new FindLast(), this::setAggregationOperation);
        copy.copyScopeFrom(source);
        return copy;
    }

    @Override
    public Expression visit(Partition source) {
        Partition copy = copyOperation(source, new Partition(), this::setAggregationOperation);
        copy.copyScopeFrom(source);
        return copy;
    }

    @Override
    public Expression visit(Reverse source) {
        return copyOperation(source, new Reverse(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(Flatten source) {
        return copyOperation(source, new Flatten(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(First f) {
        return copyOperation(f, new First(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(GetItem gi) {
        return copyOperation(gi, new GetItem(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(HasItem hi) {
        return copyOperation(hi, new HasItem(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(ContainsOnly operation) {
        return copyOperation(operation, new ContainsOnly(), this::setMatch);
    }

    @Override
    public Expression visit(ContainsExactly operation) {
        return copyOperation(operation, new ContainsExactly(), this::setMatch);
    }

    @Override
    public Expression visit(DropNulls source) {
        return copyOperation(source, new DropNulls(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(IsEmpty ie) {
        return copyOperation(ie, new IsEmpty(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(ItemPosition ip) {
        return copyOperation(ip, new ItemPosition(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(KeysOperation k) {
        KeysOperation copy = copyOperation(k, new KeysOperation(), this::setAggregationOperation);
        copy.copyFieldTypeFrom(k);
        return copy;
    }

    @Override
    public Expression visit(Last l) {
        return copyOperation(l, new Last(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(MapOperation m) {
        MapOperation copy = copyOperation(m, new MapOperation(), this::setAggregationOperation);
        copy.copyScopeFrom(m);
        return copy;
    }

    @Override
    public Expression visit(Match m) {
        return copyOperation(m, new Match(), this::setMatch);
    }

    @Override
    public Expression visit(MiddlesOperation m) {
        MiddlesOperation copy = copyOperation(m, new MiddlesOperation(), this::setAggregationOperation);
        copy.copyFieldTypeFrom(m);
        return copy;
    }

    @Override
    public Expression visit(NotEmpty ne) {
        return copyOperation(ne, new NotEmpty(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(PairOperation p) {
        return copyOperation(p, new PairOperation(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(SizeOperation s) {
        return copyOperation(s, new SizeOperation(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(SortOperation s) {
        SortOperation copy = copyOperation(s, new SortOperation(), this::setAggregationOperation);
        copy.copyDirectionsFrom(s);
        return copy;
    }

    @Override
    public Expression visit(TripleOperation t) {
        return copyOperation(t, new TripleOperation(), this::setAggregationOperation);
    }

    @Override
    public Expression visit(ValuesOperation v) {
        ValuesOperation copy = copyOperation(v, new ValuesOperation(), this::setAggregationOperation);
        copy.copyFieldTypeFrom(v);
        return copy;
    }

    @Override
    public Expression visit(And a) {
        return copyOperation(a, new And(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(Implies i) {
        return copyOperation(i, new Implies(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(Not n) {
        Not ne = new Not();
        setRightOperandNotNull(n, ne);
        return ne;
    }

    @Override
    public Expression visit(OR o) {
        return copyOperation(o, new OR(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(AddDays ad) {
        return copyOperation(ad, new AddDays(), this::setChainOperation);
    }

    @Override
    public Expression visit(AddMonths am) {
        return copyOperation(am, new AddMonths(), this::setChainOperation);
    }

    @Override
    public Expression visit(AddYears ay) {
        return copyOperation(ay, new AddYears(), this::setChainOperation);
    }

    @Override
    public Expression visit(Append a) {
        return copyOperation(a, new Append(), this::setChainOperation);
    }

    @Override
    public Expression visit(Contains c) {
        return copyOperation(c, new Contains(), this::setChainOperation);
    }

    @Override
    public Expression visit(EndsWith ew) {
        return copyOperation(ew, new EndsWith(), this::setChainOperation);
    }

    @Override
    public Expression visit(GetYear gy) {
        return copyOperation(gy, new GetYear(), this::setChainOperation);
    }

    @Override
    public Expression visit(Length l) {
        return copyOperation(l, new Length(), this::setChainOperation);
    }

    @Override
    public Expression visit(Prepend p) {
        return copyOperation(p, new Prepend(), this::setChainOperation);
    }

    @Override
    public Expression visit(SetDay sd) {
        return copyOperation(sd, new SetDay(), this::setChainOperation);
    }

    @Override
    public Expression visit(SetMonth sm) {
        return copyOperation(sm, new SetMonth(), this::setChainOperation);
    }

    @Override
    public Expression visit(SetYear sy) {
        return copyOperation(sy, new SetYear(), this::setChainOperation);
    }

    @Override
    public Expression visit(StartsWith sw) {
        return copyOperation(sw, new StartsWith(), this::setChainOperation);
    }

    @Override
    public Expression visit(SubDays sd) {
        return copyOperation(sd, new SubDays(), this::setChainOperation);
    }

    @Override
    public Expression visit(SubMonths sm) {
        return copyOperation(sm, new SubMonths(), this::setChainOperation);
    }

    @Override
    public Expression visit(SubYears sy) {
        return copyOperation(sy, new SubYears(), this::setChainOperation);
    }

    @Override
    public Expression visit(Substring s) {
        return copyOperation(s, new Substring(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToBoolean tb) {
        return copyOperation(tb, new ToBoolean(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToDate td) {
        return copyOperation(td, new ToDate(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToInteger ti) {
        return copyOperation(ti, new ToInteger(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToKey tk) {
        return copyOperation(tk, new ToKey(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToLeft tl) {
        return copyOperation(tl, new ToLeft(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToMiddle tm) {
        return copyOperation(tm, new ToMiddle(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToPair tp) {
        return copyOperation(tp, new ToPair(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToRight tr) {
        return copyOperation(tr, new ToRight(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToString ts) {
        return copyOperation(ts, new ToString(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToTriple tt) {
        return copyOperation(tt, new ToTriple(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToValue tv) {
        return copyOperation(tv, new ToValue(), this::setChainOperation);
    }

    @Override
    public Expression visit(IsNull source) {
        return copyOperation(source, new IsNull(), this::setChainOperation);
    }

    @Override
    public Expression visit(Coalesce source) {
        return copyOperation(source, new Coalesce(), this::setChainOperation);
    }

    @Override
    public Expression visit(IsBlank source) {
        return copyOperation(source, new IsBlank(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToUpperCase source) {
        return copyOperation(source, new ToUpperCase(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToLowerCase source) {
        return copyOperation(source, new ToLowerCase(), this::setChainOperation);
    }

    @Override
    public Expression visit(Replace source) {
        return copyOperation(source, new Replace(), this::setChainOperation);
    }

    @Override
    public Expression visit(Split source) {
        return copyOperation(source, new Split(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToDecimal source) {
        return copyOperation(source, new ToDecimal(), this::setChainOperation);
    }

    @Override
    public Expression visit(Round source) {
        return copyOperation(source, new Round(), this::setChainOperation);
    }

    @Override
    public Expression visit(Abs source) {
        return copyOperation(source, new Abs(), this::setChainOperation);
    }

    @Override
    public Expression visit(DecimalType source) {
        return new DecimalType();
    }

    @Override
    public Expression visit(DecimalLiteral source) {
        return new DecimalLiteral(source.getValue());
    }

    @Override
    public Expression visit(DecimalVariable source) {
        return copyVariable(source, new DecimalVariable(source.getName(), source.getValue()));
    }

    @Override
    public Expression visit(TextOperation source) {
        return copyOperation(source, source.copy(), this::setChainOperation);
    }

    @Override
    public Expression visit(Trim t) {
        return copyOperation(t, new Trim(), this::setChainOperation);
    }

    @Override
    public Expression visit(Between b) {
        return copyOperation(b, new Between(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(Equals e) {
        return copyOperation(e, new Equals(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(GreaterEqual ge) {
        return copyOperation(ge, new GreaterEqual(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(GreaterThan gt) {
        return copyOperation(gt, new GreaterThan(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(In i) {
        return copyOperation(i, new In(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(LessEqual le) {
        return copyOperation(le, new LessEqual(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(LessThan lt) {
        return copyOperation(lt, new LessThan(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(NotEquals ne) {
        return copyOperation(ne, new NotEquals(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(NotIn ni) {
        return copyOperation(ni, new NotIn(), this::setRelationalOperator);
    }

    @Override
    public Expression visit(DateOperation d) {
        return copyOperation(d, new DateOperation(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(DateTimeOperation dt) {
        return copyOperation(dt, new DateTimeOperation(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(BindingOperation d) {
        return copyOperation(d, new BindingOperation(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(ExpressionSeparator es) {
        return copyOperation(es, new ExpressionSeparator(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(AllMatch fa) {
        return copyOperation(fa, new AllMatch(), this::setIterationOperation);
    }

    @Override
    public Expression visit(AnyMatch fa) {
        return copyOperation(fa, new AnyMatch(), this::setIterationOperation);
    }

    @Override
    public Expression visit(NoneMatch fa) {
        return copyOperation(fa, new NoneMatch(), this::setIterationOperation);
    }

    @Override
    public Expression visit(Collect fe) {
        return copyOperation(fe, new Collect(), this::setIterationOperation);
    }

    @Override
    public Expression visit(Function f) {
        Function n = new Function(f.getDirectBinding());
        n.setConfigurationRegistry(f.getConfigurationRegistry());
        setLeftRightOperandNotNull(f, n);
        return n;
    }

    @Override
    public Expression visit(Invoke i) {
        return copyOperation(i, new Invoke(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(LeftPriority lp) {
        return copyOperation(lp, new LeftPriority(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(PrintOperation p) {
        return copyOperation(p, new PrintOperation(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(RightPriority rp) {
        return copyOperation(rp, new RightPriority(), this::setLeftRightOperandNotNull);
    }

    @Override
    public Expression visit(Today t) {
        return copyOperation(t, new Today(), this::setLeftRightOperandNotNull);
    }

    private <T extends VariableExpression<?>> T copyVariable(T source, T copy) {
        copy.setOperandType(source.getOperandType());
        copy.setImplicitSelf(source.hasImplicitSelf());
        return copy;
    }

    @Override
    public Expression visit(TupleType source) {
        return new TupleType();
    }

    @Override
    public Expression visit(TupleListType source) {
        return new TupleListType();
    }

    @Override
    public Expression visit(TupleLiteral source) {
        return new TupleLiteral(source.getValue());
    }

    @Override
    public Expression visit(TupleVariable source) {
        TupleVariable copy = new TupleVariable(source.getName());
        copy.setValue(source.getValue());
        return copyVariable(source, copy);
    }

    @Override
    public Expression visit(TupleGet source) {
        return copyOperation(source, new TupleGet(), this::setChainOperation);
    }

    @Override
    public Expression visit(ToTuple source) {
        ToTuple copy = copyOperation(source, new ToTuple(), this::setAggregationOperation);
        copy.copyFieldsFrom(source);
        return copy;
    }

    @Override
    public Expression visit(TupleListOperation source) {
        TupleListOperation copy = copyOperation(source, new TupleListOperation(), this::setAggregationOperation);
        copy.copyFieldsFrom(source);
        return copy;
    }

    @Override
    public Expression visit(TupleSelect source) {
        TupleSelect copy = copyOperation(source, new TupleSelect(), this::setAggregationOperation);
        copy.copyFieldsFrom(source);
        return copy;
    }

    private <T extends OperationExpression> T copyOperation(
            T source, T copy, BiConsumer<? super T, ? super T> copyOperands) {
        copyOperands.accept(source, copy);
        return copy;
    }

    protected void setLeftRightOperandNotNull(OperationExpression o, OperationExpression n) {
        setLeftOperandNotNull(o, n);
        setRightOperandNotNull(o, n);
    }

    protected void setLeftOperandNotNull(OperationExpression o, OperationExpression n) {
        if (o.getLeftOperand() != null) {
            n.setLeftOperand(o.getLeftOperand().accept(this));
        }
    }

    protected void setRightOperandNotNull(OperationExpression o, OperationExpression n) {
        if (o.getRightOperand() != null) {
            n.setRightOperand(o.getRightOperand().accept(this));
        }
    }

    protected void setListLiteralOperation(ListLiteralOperationExpression o, ListLiteralOperationExpression n) {
        if (o.getRightListOperand() != null) {
            n.setRightListOperand(transformedList(o.getRightListOperand()));
        }
    }

    protected void setAggregationOperation(AggregationOperationExpression o, AggregationOperationExpression n) {
        setLeftOperandNotNull(o, n);
        if (o.getRightListOperand() != null) {
            n.setRightListOperand(transformedList(o.getRightListOperand()));
        }
    }

    protected void setArithmeticOperation(ArithmeticOperationExpression o, ArithmeticOperationExpression n) {
        setLeftRightOperandNotNull(o, n);
    }

    protected void setConditionOperation(ConditionOperationExpression o, ConditionOperationExpression n) {
        setLeftRightOperandNotNull(o, n);

        if (o.getCondition() != null) {
            n.setCondition(o.getCondition().accept(this));
        }

        if (o.getThenOperand() != null) {
            n.setThenOperand(o.getThenOperand().accept(this));
        }

        if (o.getElseOperand() != null) {
            n.setElseOperand(o.getElseOperand().accept(this));
        }
    }

    protected void setMatch(Match o, Match n) {
        if (o.getLeftListOperand() != null) {
            n.setLeftListOperand(transformedList(o.getLeftListOperand()));
        }
    }

    protected void setChainOperation(ChainOperationExpression o, ChainOperationExpression n) {
        setLeftOperandNotNull(o, n);
        if (o.getRightListOperand() != null) {
            n.setRightListOperand(transformedList(o.getRightListOperand()));
        }
    }

    protected void setRelationalOperator(RelationalOperationExpression o, RelationalOperationExpression n) {
        setLeftRightOperandNotNull(o, n);
    }

    protected void setIterationOperation(IterationOperationExpression o, IterationOperationExpression n) {
        n.copyScopeFrom(o);
        setAggregationOperation(o, n);
        n.setElementType(o.getElementType());
        if (o.getReferenceContext() != null) {
            n.setReferenceContext(o.getReferenceContext().accept(this));
        }
        if (o.getDerivedContext() != null) {
            n.setDerivedContext((NamedExpression) o.getDerivedContext().accept(this));
        }
        if (o.getRightOperand() != null) {
            n.setRightOperand(o.getRightOperand().accept(this));
        }
    }

    protected List<Expression> transformedList(List<Expression> l) {
        return l.stream()
                .map(e -> e.accept(this))
                .collect(Collectors.toList());
    }
}