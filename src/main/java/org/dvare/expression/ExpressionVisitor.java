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

public interface ExpressionVisitor<T> {
    default T visit(TupleType expression) {
        throw new UnsupportedOperationException("Visitor does not support TupleType");
    }

    default T visit(TupleListType expression) {
        throw new UnsupportedOperationException("Visitor does not support TupleListType");
    }

    default T visit(TupleLiteral expression) {
        throw new UnsupportedOperationException("Visitor does not support TupleLiteral");
    }

    default T visit(TupleVariable expression) {
        throw new UnsupportedOperationException("Visitor does not support TupleVariable");
    }

    default T visit(TupleListOperation expression) {
        throw new UnsupportedOperationException("Visitor does not support TupleListOperation");
    }

    default T visit(ToTuple expression) {
        throw new UnsupportedOperationException("Visitor does not support ToTuple");
    }

    default T visit(TupleGet expression) {
        throw new UnsupportedOperationException("Visitor does not support TupleGet");
    }

    default T visit(TupleSelect expression) {
        throw new UnsupportedOperationException("Visitor does not support TupleSelect");
    }

    // basic
    default T visit(RuleProgram source) {
        throw new UnsupportedOperationException("Visitor does not support RuleProgram");
    }

    default T visit(RuleCall source) {
        throw new UnsupportedOperationException("Visitor does not support RuleCall");
    }

    T visit(FunctionExpression f);
    T visit(NamedExpression n);
    T visit(BooleanExpression b);

    // datatype
    T visit(BooleanListType bl);
    T visit(BooleanType b);
    T visit(DateListType dl);
    T visit(DateTimeListType dtl);
    T visit(ListType l);
    T visit(DateTimeType dt);
    T visit(DateType d);
    T visit(FloatListType fl);
    T visit(FloatType f);
    T visit(IntegerListType il);
    T visit(IntegerType i);
    T visit(NullType n);
    T visit(PairListType pl);
    T visit(PairType p);
    T visit(RegexType r);
    T visit(SimpleDateListType sdl);
    T visit(SimpleDateType sd);
    T visit(StringListType sl);
    T visit(StringType s);
    T visit(TripleListType tl);
    T visit(TripleType t);

    // literal
    T visit(BooleanLiteral b);
    T visit(DateLiteral d);
    T visit(DateTimeLiteral dt);
    T visit(FloatLiteral f);
    T visit(IntegerLiteral i);
    T visit(ListLiteral l);
    T visit(NullLiteral<?> n);
    T visit(PairLiteral p);
    T visit(RegexLiteral r);
    T visit(SimpleDateLiteral sd);
    T visit(StringLiteral s);
    T visit(TripleLiteral t);

    // variable
    T visit(BooleanVariable b);
    T visit(DateTimeVariable dt);
    T visit(DateVariable d);
    T visit(FloatVariable f);
    T visit(IntegerVariable i);
    T visit(ListVariable l);
    T visit(PairVariable p);
    T visit(RegexVariable r);
    T visit(SimpleDateVariable sd);
    T visit(StringVariable s);
    T visit(TripleVariable t);

    // operation
    T visit(AssignOperationExpression a);
    T visit(CompositeOperationExpression c);
    T visit(IterationOperationExpression i);
    T visit(ListLiteralOperationENDExpression lle);
    default T visit(IntegerRange source) {
        throw new UnsupportedOperationException("Visitor does not support IntegerRange");
    }

    T visit(ListLiteralOperationExpression ll);

    // aggregation
    T visit(Maximum m);
    T visit(Mean m);
    T visit(Median m);
    T visit(Minimum m);
    T visit(Count operation);
    T visit(Shortest operation);
    T visit(Longest operation);
    T visit(WeightedMean operation);
    default T visit(FieldAggregate source) {
        throw new UnsupportedOperationException("Visitor does not support FieldAggregate");
    }

    T visit(GroupBy operation);
    T visit(Mode m);
    T visit(Sum s);

    // arithmetic
    T visit(Add a);
    T visit(Divide d);
    T visit(Max m);
    T visit(Min m);
    T visit(Multiply m);
    T visit(Power p);
    T visit(Subtract s);

    default T visit(CaseExpression source) {
        throw new UnsupportedOperationException("Visitor does not support CaseExpression");
    }

    // flow
    T visit(ELSE e);
    T visit(ENDIF e);
    T visit(IF i);
    T visit(TernaryOperation t);
    T visit(THEN t);

    // list
    T visit(ContainsAll operation);
    T visit(DistinctOperation d);
    T visit(TakeOperation operation);
    T visit(SkipOperation operation);

    default T visit(FindFirst source) {
        throw new UnsupportedOperationException("Visitor does not support FindFirst");
    }

    default T visit(FindLast source) {
        throw new UnsupportedOperationException("Visitor does not support FindLast");
    }

    default T visit(Partition source) {
        throw new UnsupportedOperationException("Visitor does not support Partition");
    }

    default T visit(Reverse source) {
        throw new UnsupportedOperationException("Visitor does not support Reverse");
    }

    default T visit(Flatten source) {
        throw new UnsupportedOperationException("Visitor does not support Flatten");
    }

    T visit(JoinOperation join);
    T visit(FilterOperation f);
    T visit(First f);
    T visit(GetItem gi);
    T visit(HasItem hi);
    T visit(ContainsOnly operation);
    T visit(ContainsAny operation);
    T visit(ContainsNone operation);
    T visit(ContainsExactly operation);

    default T visit(DropNulls source) {
        throw new UnsupportedOperationException("Visitor does not support DropNulls");
    }

    T visit(IsEmpty ie);
    T visit(ItemPosition ip);
    T visit(KeysOperation k);
    T visit(Last l);
    T visit(MapOperation m);
    T visit(Match m);
    T visit(MiddlesOperation m);
    T visit(NotEmpty ne);
    T visit(PairOperation p);
    T visit(SizeOperation s);
    T visit(SortOperation s);
    T visit(TripleOperation t);
    T visit(ValuesOperation v);

    // logical
    T visit(And a);
    T visit(Implies i);
    T visit(Not n);
    T visit(OR o);

    default T visit(TextOperation source) {
        throw new UnsupportedOperationException("Visitor does not support TextOperation");
    }

    // predefined
    T visit(AddDays ad);
    T visit(AddMonths am);
    T visit(AddYears ay);
    T visit(Append a);
    T visit(Contains c);
    T visit(EndsWith ew);
    T visit(GetYear gy);
    T visit(Length l);
    T visit(Prepend p);
    T visit(SetDay sd);
    T visit(SetMonth sm);
    T visit(SetYear sy);
    T visit(StartsWith sw);
    T visit(SubDays sd);
    T visit(SubMonths sm);
    T visit(SubYears sy);
    T visit(Substring s);
    T visit(ToBoolean tb);
    T visit(ToDate td);
    T visit(ToInteger ti);
    T visit(ToKey tk);
    T visit(ToLeft tl);
    T visit(ToMiddle tm);
    T visit(ToPair tp);
    T visit(ToRight tr);
    T visit(ToString ts);
    T visit(ToTriple tt);
    T visit(ToValue tv);
    T visit(IsNull source);
    T visit(Coalesce source);
    T visit(IsBlank source);
    T visit(ToUpperCase source);
    T visit(ToLowerCase source);
    T visit(Replace source);
    T visit(Split source);
    T visit(ToDecimal source);
    T visit(Round source);
    T visit(Abs source);
    T visit(DecimalType source);
    T visit(DecimalLiteral source);
    T visit(DecimalVariable source);
    T visit(Trim t);

    // relational
    T visit(Between b);
    T visit(Equals e);
    T visit(GreaterEqual ge);
    T visit(GreaterThan gt);
    T visit(In i);
    T visit(LessEqual le);
    T visit(LessThan lt);
    T visit(NotEquals ne);
    T visit(NotIn ni);

    // utility
    T visit(DateOperation d);
    T visit(DateTimeOperation dt);
    T visit(BindingOperation d);
    T visit(ExpressionSeparator es);
    T visit(AllMatch fa);

    T visit(AnyMatch fa);

    T visit(NoneMatch fa);
    T visit(Collect fe);
    T visit(Function f);
    T visit(Invoke i);
    T visit(LeftPriority lp);
    T visit(PrintOperation p);
    T visit(RightPriority rp);
    T visit(Today t);
}
