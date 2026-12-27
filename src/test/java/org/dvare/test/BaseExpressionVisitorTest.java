package org.dvare.test;

import org.dvare.expression.*;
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
import org.dvare.util.Pair;
import org.dvare.util.Triple;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class BaseExpressionVisitorTest {
    private final BaseExpressionVisitor v = new BaseExpressionVisitor();

    @Test
    public void copiesFunctionExpression() {
        FunctionExpression o = new FunctionExpression("Func1", null);
        o.addParameter(new NamedExpression("S1"));
        o.addParameter(new NamedExpression("I1"));

        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);

        Assertions.assertEquals(o.getClass(), e.getClass());
        FunctionExpression n = (FunctionExpression) e;

        Assertions.assertEquals(o.name.toString(), n.name.toString());
        Assertions.assertEquals(o.getParameters().size(), n.getParameters().size());
        for (int i = 0; i < o.getParameters().size(); i++) {
            Assertions.assertEquals(o.getParameters().get(i).toString(), n.getParameters().get(i).toString());
        }
    }

    @Test
    public void copiesNamedExpression() {
        NamedExpression o = new NamedExpression("name");
        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);

        Assertions.assertEquals(o.getClass(), e.getClass());
        NamedExpression n = (NamedExpression) e;

        Assertions.assertEquals(o.getName(), n.getName());
    }

    private void visitBooleanExpression(boolean val) {
        BooleanExpression o = new BooleanExpression("bn", val);
        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);

        Assertions.assertEquals(o.getClass(), e.getClass());
        BooleanExpression n = (BooleanExpression) e;

        Assertions.assertEquals(o.getName(), n.getName());
        Assertions.assertEquals(o.isValue(), n.isValue());
    }

    @Test
    public void copiesBooleanExpression() {
        visitBooleanExpression(true);
        visitBooleanExpression(false);
    }

    private  <T extends DataTypeExpression> void visitDataTypeExpression(Class<T> clazz) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();
            Expression e = o.accept(v);
            Assertions.assertNotEquals(o, e);
            Assertions.assertEquals(o.getClass(), e.getClass());
            T n = clazz.cast(e);
            Assertions.assertEquals(o.getDataType(), n.getDataType());
        } catch (InstantiationException | InvocationTargetException | IllegalAccessException |
                 NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesBooleanListType() {
        visitDataTypeExpression(BooleanListType.class);
    }

    @Test
    public void copiesBooleanType() {
        visitDataTypeExpression(BooleanType.class);
    }

    @Test
    public void copiesDateListType() {
        visitDataTypeExpression(DateListType.class);
    }

    @Test
    public void copiesDateTimeListType() {
        visitDataTypeExpression(DateTimeListType.class);
    }

    @Test
    public void copiesListType() {
        visitDataTypeExpression(ListType.class);
    }

    @Test
    public void copiesDateTimeType() {
        visitDataTypeExpression(DateTimeType.class);
    }

    @Test
    public void copiesDateType() {
        visitDataTypeExpression(DateType.class);
    }

    @Test
    public void copiesFloatListType() {
        visitDataTypeExpression(FloatListType.class);
    }

    @Test
    public void copiesFloatType() {
        visitDataTypeExpression(FloatType.class);
    }

    @Test
    public void copiesIntegerListType() {
        visitDataTypeExpression(IntegerListType.class);
    }

    @Test
    public void copiesIntegerType() {
        visitDataTypeExpression(IntegerType.class);
    }

    @Test
    public void copiesNullType() {
        visitDataTypeExpression(NullType.class);
    }

    @Test
    public void copiesPairListType() {
        visitDataTypeExpression(PairListType.class);
    }

    @Test
    public void copiesPairType() {
        visitDataTypeExpression(PairType.class);
    }

    @Test
    public void copiesRegexType() {
        visitDataTypeExpression(RegexType.class);
    }

    @Test
    public void copiesSimpleDateListType() {
        visitDataTypeExpression(SimpleDateListType.class);
    }

    @Test
    public void copiesSimpleDateType() {
        visitDataTypeExpression(SimpleDateType.class);
    }

    @Test
    public void copiesStringListType() {
        visitDataTypeExpression(StringListType.class);
    }

    @Test
    public void copiesStringType() {
        visitDataTypeExpression(StringType.class);
    }

    @Test
    public void copiesTripleListType() {
        visitDataTypeExpression(TripleListType.class);
    }

    @Test
    public void copiesTripleType() {
        visitDataTypeExpression(TripleType.class);
    }

    private <T extends LiteralExpression<?>> T visitLiteralExpression(T o) {
        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);
        Assertions.assertEquals(o.getClass(), e.getClass());
        @SuppressWarnings("unchecked") T n = (T) e;

        Assertions.assertEquals(o.getType(), n.getType());
        Assertions.assertEquals(o.getValue(), n.getValue());

        Assertions.assertEquals(o.toString(), n.toString());

        return n;
    }

    @Test
    public void copiesBooleanLiteral() {
        visitLiteralExpression(new BooleanLiteral(true));
        visitLiteralExpression(new BooleanLiteral(false));
    }

    @Test
    public void copiesDateLiteral() {
        visitLiteralExpression(new DateLiteral(LocalDate.now()));
    }

    @Test
    public void copiesDateTimeLiteral() {
        visitLiteralExpression(new DateTimeLiteral(LocalDateTime.now()));
    }

    @Test
    public void copiesFloatLiteral() {
        visitLiteralExpression(new FloatLiteral(13.8F));
    }

    @Test
    public void copiesIntegerLiteral() {
        visitLiteralExpression(new IntegerLiteral(43));
    }

    @Test
    public void copiesListLiteral() {
        List<Integer> l = List.of(0, 1, 2, 3);
        ListLiteral o = new ListLiteral(l, IntegerType.class);
        ListLiteral n = visitLiteralExpression(o);
        Assertions.assertEquals(o.getListType(), n.getListType());
        Assertions.assertEquals(o.getSize(), n.getSize());
    }

    @Test
    public void copiesNullLiteral() {
        visitLiteralExpression(new NullLiteral<>());
    }

    @Test
    public void copiesPairLiteral() {
        Pair.PairImpl<String, String> o = new Pair.PairImpl<>("A", "B");
        PairLiteral n = visitLiteralExpression(new PairLiteral(o));
        Assertions.assertEquals(o.left, n.getValue().getLeft());
        Assertions.assertEquals(o.right, n.getValue().getRight());
    }

    @Test
    public void copiesRegexLiteral() {
        visitLiteralExpression(new RegexLiteral("\\s+"));
    }

    @Test
    public void copiesSimpleDateLiteral() {
        visitLiteralExpression(new SimpleDateLiteral(new Date()));
    }

    @Test
    public void copiesStringLiteral() {
        visitLiteralExpression(new StringLiteral("abcdefg"));
    }

    @Test
    public void copiesTripleLiteral() {
        Triple.TripleImpl<String, String, String> o = new Triple.TripleImpl<>("A", "B", "C");
        TripleLiteral n = visitLiteralExpression(new TripleLiteral(o));
        Assertions.assertEquals(o.left, n.getValue().getLeft());
        Assertions.assertEquals(o.middle, n.getValue().getMiddle());
        Assertions.assertEquals(o.right, n.getValue().getRight());
    }

    private <T extends VariableExpression<?>> T visitVariableExpression(T o) {
        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);
        Assertions.assertEquals(o.getClass(), e.getClass());
        @SuppressWarnings("unchecked") T n = (T) e;

        Assertions.assertEquals(o.getName(), n.getName());
        Assertions.assertEquals(o.getType(), n.getType());
        Assertions.assertEquals(o.getValue(), n.getValue());
        Assertions.assertEquals(o.getOperandType(), n.getOperandType());

        Assertions.assertEquals(o.toString(), n.toString());

        return n;
    }

    @Test
    public void copiesBooleanVariable() {
        visitVariableExpression(new BooleanVariable("b1", true));
        visitVariableExpression(new BooleanVariable("b1", false));
    }

    @Test
    public void copiesDateTimeVariable() {
        visitVariableExpression(new DateTimeVariable("dt", LocalDateTime.now()));
    }

    @Test
    public void copiesDateVariable() {
        visitVariableExpression(new DateVariable("d", LocalDate.now()));
    }

    @Test
    public void copiesFloatVariable() {
        visitVariableExpression(new FloatVariable("f", 0.123F));
    }

    @Test
    public void copiesIntegerVariable() {
        visitVariableExpression(new IntegerVariable("i", 8213));
    }

    @Test
    public void copiesListVariable() {
        List<Integer> l = List.of(0, 1, 2, 3);
        ListVariable o = new ListVariable("l", IntegerType.class);
        o.setValue(l);
        ListVariable n = visitVariableExpression(o);
        Assertions.assertEquals(o.getListType(), n.getListType());
        Assertions.assertEquals(o.getSize(), n.getSize());
        for (int i = 0; i < l.size(); i++) {
            Assertions.assertEquals(o.getValue().get(i), n.getValue().get(i));
        }
    }

    @Test
    public void copiesPairVariable() {
        Pair<String, String> p = new Pair.PairImpl<>("A", "B");
        PairVariable o = new PairVariable("o");
        o.setValue(p);
        PairVariable n = visitVariableExpression(o);
        Assertions.assertEquals(o.getValue().getLeft(), n.getValue().getLeft());
        Assertions.assertEquals(o.getValue().getRight(), n.getValue().getRight());
    }

    @Test
    public void copiesRegexVariable() {
        visitVariableExpression(new RegexVariable("r", "\\s+"));
    }

    @Test
    public void copiesSimpleDateVariable() {
        visitVariableExpression(new SimpleDateVariable("sd", new Date()));
    }

    @Test
    public void copiesStringVariable() {
        visitVariableExpression(new StringVariable("s", "value"));
    }

    @Test
    public void copiesTripleVariable() {
        Triple<String, String, String> t = new Triple.TripleImpl<>("A", "B", "C");
        TripleVariable o = new TripleVariable("t");
        o.setValue(t);
        TripleVariable n = visitVariableExpression(o);
        Assertions.assertEquals(o.getValue().getLeft(), n.getValue().getLeft());
        Assertions.assertEquals(o.getValue().getMiddle(), n.getValue().getMiddle());
        Assertions.assertEquals(o.getValue().getRight(), n.getValue().getRight());
    }


    @Test
    public void copiesAssignOperationExpression() {
        StringVariable ol = new StringVariable("s");
        StringLiteral or = new StringLiteral("value");
        AssignOperationExpression o = new AssignOperationExpression();
        o.setLeftOperand(ol);
        o.setRightOperand(or);

        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);

        Assertions.assertEquals(o.getClass(), e.getClass());
        AssignOperationExpression n = (AssignOperationExpression) e;

        Assertions.assertEquals(o.getLeftOperand().getClass(), n.getLeftOperand().getClass());
        Assertions.assertEquals(o.getRightOperand().getClass(), n.getRightOperand().getClass());

        StringVariable nl = (StringVariable) n.getLeftOperand();
        Assertions.assertEquals(ol.getName(), nl.getName());
        Assertions.assertEquals(ol.getType(), nl.getType());
        Assertions.assertEquals(ol.getValue(), nl.getValue());
        Assertions.assertEquals(ol.getOperandType(), nl.getOperandType());

        StringLiteral nr = (StringLiteral) n.getRightOperand();
        Assertions.assertEquals(or.getType(), nr.getType());
        Assertions.assertEquals(or.getValue(), nr.getValue());

        Assertions.assertEquals(o.toString(), n.toString());
    }

    @Test
    public void copiesCompositeOperationExpression() {
        List<Expression> ol = List.of(new StringLiteral("A"), new StringLiteral("B"), new StringLiteral("C"));
        CompositeOperationExpression o = new CompositeOperationExpression(ol);

        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);

        Assertions.assertEquals(o.getClass(), e.getClass());
        CompositeOperationExpression n = (CompositeOperationExpression) e;

        Assertions.assertEquals(o.getExpressions().size(), n.getExpressions().size());

        for (int i = 0; i < o.getExpressions().size(); i++) {
            Expression oe = o.getExpressions().get(i);
            Expression ne = n.getExpressions().get(i);
            Assertions.assertEquals(oe.getClass(), ne.getClass());

            StringLiteral os = (StringLiteral) oe;
            StringLiteral ns = (StringLiteral) ne;

            Assertions.assertEquals(os.getType(), ns.getType());
            Assertions.assertEquals(os.getValue(), ns.getValue());
        }

        Assertions.assertEquals(o.toString(), n.toString());
    }

    private <T extends IterationOperationExpression> T visitIterationOperationExpression(T o) {
        o.setReferenceContext(new NamedExpression("ref"));
        o.setDerivedContext(new NamedExpression("der"));
        o.setLeftOperand(new PrintOperation());
        o.setRightOperand(new PrintOperation());

        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);

        Assertions.assertEquals(o.getClass(), e.getClass());
        @SuppressWarnings("unchecked") T n = (T) e;

        Assertions.assertEquals(o.getOperationType(), n.getOperationType());
        Assertions.assertEquals(o.getDerivedContext().getName(), n.getDerivedContext().getName());
        Assertions.assertEquals(o.getReferenceContext().toString(), n.getReferenceContext().toString());

        Assertions.assertEquals(o.getLeftOperand().getClass(), n.getLeftOperand().getClass());
        Assertions.assertEquals(o.getRightOperand().getClass(), n.getRightOperand().getClass());

        Assertions.assertEquals(o.toString(), n.toString());

        return n;
    }

    @Test
    public void copiesIterationOperationExpression() {
        IterationOperationExpression o = new IterationOperationExpression(OperationType.ALL_MATCH);
        visitIterationOperationExpression(o);
    }

    @Test
    public void copiesListLiteralOperationEndExpression() {
        ListLiteralOperationENDExpression o = new ListLiteralOperationENDExpression();
        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);
        Assertions.assertEquals(o.getClass(), e.getClass());
    }

    @Test
    public void copiesListLiteralOperationExpression() {
        ListLiteralOperationExpression o = new ListLiteralOperationExpression();
        List<Expression> ol = List.of(new StringLiteral("A"), new StringLiteral("B"), new StringLiteral("C"));
        o.setRightListOperand(ol);

        Expression e = o.accept(v);
        Assertions.assertNotEquals(o, e);

        Assertions.assertEquals(o.getClass(), e.getClass());
        ListLiteralOperationExpression n = (ListLiteralOperationExpression) e;

        Assertions.assertEquals(o.getSize(), n.getSize());

        for (int i = 0; i < o.getSize(); i++) {
            Expression oe = o.getRightListOperand().get(i);
            Expression ne = n.getRightListOperand().get(i);
            Assertions.assertEquals(oe.getClass(), ne.getClass());

            StringLiteral os = (StringLiteral) oe;
            StringLiteral ns = (StringLiteral) ne;

            Assertions.assertEquals(os.getType(), ns.getType());
            Assertions.assertEquals(os.getValue(), ns.getValue());
        }

        Assertions.assertEquals(o.toString(), n.toString());
    }

    private <T extends AggregationOperationExpression> void visitAggregationOperationExpression(Class<T> clazz, int rightOperandSize) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();

            ListLiteralOperationExpression ole = new ListLiteralOperationExpression();
            List<Expression> ol = List.of(new IntegerLiteral(1), new IntegerLiteral(2), new IntegerLiteral(3));
            ole.setRightListOperand(ol);
            o.setLeftOperand(ole);

            if (rightOperandSize > 0) {
                List<Expression> l = new ArrayList<Expression>();
                for (int i = 0; i < rightOperandSize; i++) {
                    IntegerLiteral e = new IntegerLiteral(i);
                    l.add(e);
                }
                o.setRightListOperand(l);
            }

            Expression e = o.accept(v);
            Assertions.assertNotEquals(o, e);
            Assertions.assertEquals(o.getClass(), e.getClass());

            T n = clazz.cast(e);
            Assertions.assertEquals(o.getLeftOperand().getClass(), n.getLeftOperand().getClass());

            // new left operand
            Expression nlo = n.getLeftOperand();
            Assertions.assertEquals(ole.getClass(), nlo.getClass());
            ListLiteralOperationExpression nle = (ListLiteralOperationExpression) nlo;
            Assertions.assertEquals(ole.getSize(), nle.getSize());

            for (int i = 0; i < ole.getSize(); i++) {
                Expression oe = ole.getRightListOperand().get(i);
                Expression ne = nle.getRightListOperand().get(i);
                Assertions.assertEquals(oe.getClass(), ne.getClass());

                IntegerLiteral oi = (IntegerLiteral) oe;
                IntegerLiteral ni = (IntegerLiteral) ne;

                Assertions.assertEquals(oi.getType(), ni.getType());
                Assertions.assertEquals(oi.getValue(), ni.getValue());
            }

            // new right operand
            List<Expression> nro = n.getRightListOperand();
            Assertions.assertEquals(rightOperandSize, o.getRightListOperand().size());
            Assertions.assertEquals(o.getRightListOperand().size(), nro.size());

            if (rightOperandSize > 0) {
                List<Expression> oro = o.getRightListOperand();

                for (int i = 0; i < rightOperandSize; i++) {
                    Expression ore = oro.get(i);
                    Expression nre = nro.get(i);
                    Assertions.assertEquals(ore.getClass(), nre.getClass());

                    IntegerLiteral orev = (IntegerLiteral) ore;
                    IntegerLiteral nrev = (IntegerLiteral) nre;
                    Assertions.assertEquals(orev.getValue(), nrev.getValue());
                }
            }

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesMaximum() {
        visitAggregationOperationExpression(Maximum.class, 0);
    }

    @Test
    public void copiesMean() {
        visitAggregationOperationExpression(Mean.class, 0);
    }

    @Test
    public void copiesMedian() {
        visitAggregationOperationExpression(Median.class, 0);
    }

    @Test
    public void copiesMinimum() {
        visitAggregationOperationExpression(Minimum.class, 0);
    }

    @Test
    public void copiesMode() {
        visitAggregationOperationExpression(Mode.class, 0);
    }

    @Test
    public void copiesSum() {
        visitAggregationOperationExpression(Sum.class, 0);
    }

    private <T extends ArithmeticOperationExpression> void visitArithmeticOperationExpression(Class<T> clazz) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();
            IntegerLiteral ol = new IntegerLiteral(3);
            IntegerLiteral or = new IntegerLiteral(2);
            o.setLeftOperand(ol);
            o.setRightOperand(or);

            Expression e = o.accept(v);
            Assertions.assertNotEquals(o, e);
            Assertions.assertEquals(o.getClass(), e.getClass());

            T n = clazz.cast(e);
            Assertions.assertEquals(o.getLeftOperand().getClass(), n.getLeftOperand().getClass());

            Expression nlo = n.getLeftOperand();
            Assertions.assertEquals(ol.getClass(), nlo.getClass());
            IntegerLiteral nle = (IntegerLiteral) nlo;
            Assertions.assertEquals(ol.getType(), nle.getType());
            Assertions.assertEquals(ol.getValue(), nle.getValue());

            Expression nro = n.getRightOperand();
            Assertions.assertEquals(or.getClass(), nro.getClass());
            IntegerLiteral nre = (IntegerLiteral) nro;
            Assertions.assertEquals(or.getType(), nre.getType());
            Assertions.assertEquals(or.getValue(), nre.getValue());

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesAdd() {
        visitArithmeticOperationExpression(Add.class);
    }

    @Test
    public void copiesDivide() {
        visitArithmeticOperationExpression(Divide.class);
    }

    @Test
    public void copiesMax() {
        visitArithmeticOperationExpression(Max.class);
    }

    @Test
    public void copiesMin() {
        visitArithmeticOperationExpression(Min.class);
    }

    @Test
    public void copiesMultiply() {
        visitArithmeticOperationExpression(Multiply.class);
    }

    @Test
    public void copiesPower() {
        visitArithmeticOperationExpression(Power.class);
    }

    @Test
    public void copiesSubtract() {
        visitArithmeticOperationExpression(Subtract.class);
    }

    private <T extends ConditionOperationExpression> void visitConditionOperationExpression(Class<T> clazz) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();
            Equals oc = new Equals();
            oc.setLeftOperand(new IntegerVariable("I"));
            oc.setRightOperand(new IntegerLiteral(5));
            o.setCondition(oc);
            AssignOperationExpression ot = new AssignOperationExpression();
            ot.setLeftOperand(new IntegerVariable("J"));
            ot.setRightOperand(new IntegerLiteral(1));
            o.setThenOperand(ot);
            AssignOperationExpression oe = new AssignOperationExpression();
            oe.setLeftOperand(new IntegerVariable("J"));
            oe.setRightOperand(new IntegerLiteral(2));
            o.setElseOperand(oe);

            Expression e = o.accept(v);
            Assertions.assertNotEquals(o, e);
            Assertions.assertEquals(o.getClass(), e.getClass());

            T n = clazz.cast(e);

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesElse() {
        visitConditionOperationExpression(ELSE.class);
    }

    @Test
    public void copiesEndIf() {
        visitConditionOperationExpression(ENDIF.class);
    }

    @Test
    public void copiesIf() {
        visitConditionOperationExpression(IF.class);
    }

    @Test
    public void copiesTernaryOperation() {
        visitConditionOperationExpression(TernaryOperation.class);
    }

    @Test
    public void copiesThen() {
        visitConditionOperationExpression(THEN.class);
    }

    private <T extends LiteralExpression<?>> void compareListLiterals(Expression ol, Expression nl, Class<T> elementClass) {
        if (ol.getClass() != ListLiteral.class) {
            Assertions.fail("ol is not a ListLiteral but " + ol.getClass());
            return;
        }
        if (nl.getClass() != ListLiteral.class) {
            Assertions.fail("nl is not a ListLiteral but " + nl.getClass());
            return;
        }

        ListLiteral l1 = (ListLiteral) ol;
        ListLiteral l2 = (ListLiteral) nl;

        Assertions.assertEquals(l1.getListType(), l2.getListType());
        Assertions.assertEquals(l1.getSize(), l2.getSize());

        for (int i = 0; i < l1.getSize(); i++) {
            Object l1e = l1.getValue().get(i);
            Object l2e = l2.getValue().get(i);
            Assertions.assertEquals(elementClass, l1e.getClass());
            Assertions.assertEquals(l1e.getClass(), l2e.getClass());

            T l1v = elementClass.cast(l1e);
            T l2v = elementClass.cast(l2e);

            Assertions.assertEquals(l1v.getType(), l2v.getType());
            Assertions.assertEquals(l1v.getType(), l2v.getType());
        }
    }

    private <T extends Match> void visitMatchClass(Class<T> clazz) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();
            ListLiteral ol1 = new ListLiteral(
                    List.of(
                            new IntegerLiteral(1),
                            new IntegerLiteral(2),
                            new IntegerLiteral(3)
                    ),
                    IntegerType.class
            );
            ListLiteral ol2 = new ListLiteral(
                    List.of(
                            new IntegerLiteral(1),
                            new IntegerLiteral(2),
                            new IntegerLiteral(3)
                    ),
                    IntegerType.class
            );
            List<Expression> ol = List.of(ol1, ol2);
            o.setLeftListOperand(ol);

            Expression e = o.accept(v);
            Assertions.assertNotEquals(o, e);
            Assertions.assertEquals(o.getClass(), e.getClass());

            T n = clazz.cast(e);

            Assertions.assertEquals(o.getLeftListOperand().size(), n.getLeftListOperand().size());

            Expression nl1e = n.getLeftListOperand().get(0);
            Assertions.assertEquals(ol1.getClass(), nl1e.getClass());
            ListLiteral nl1 = (ListLiteral) nl1e;
            compareListLiterals(ol1, nl1, IntegerLiteral.class);

            Expression nl2e = n.getLeftListOperand().get(1);
            Assertions.assertEquals(ol2.getClass(), nl2e.getClass());
            ListLiteral nl2 = (ListLiteral) nl2e;
            compareListLiterals(ol2, nl2, IntegerLiteral.class);

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    private <T extends ListOperationExpression> void visitListOperationExpression(Class<T> clazz) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();
            ListLiteral ol = new ListLiteral(
                    List.of(
                            new IntegerLiteral(1),
                            new IntegerLiteral(2),
                            new IntegerLiteral(3)
                    ),
                    IntegerType.class
            );

            o.setLeftOperand(ol);
            Equals or = new Equals();
            IntegerVariable orlv = new IntegerVariable("I");
            or.setLeftOperand(orlv);
            IntegerVariable orrv = new IntegerVariable("J");
            or.setRightOperand(orrv);
            o.setRightListOperand(List.of(or));
            o.setRightOperand(or);

            Expression e = o.accept(v);
            Assertions.assertNotEquals(o, e);
            Assertions.assertEquals(o.getClass(), e.getClass());
            T n = clazz.cast(e);

            // new left operand
            Expression nl = n.getLeftOperand();
            compareListLiterals(ol, nl, IntegerLiteral.class);

            // new right operand
            List<Expression> nrlo = n.getRightListOperand();
            Assertions.assertEquals(o.getRightListOperand().size(), nrlo.size());
            Equals nr = (Equals) (nrlo.get(0));
            Assertions.assertEquals(or.getClass(), nr.getClass());

            Expression nrl = nr.getLeftOperand();
            Assertions.assertEquals(or.getLeftOperand().getClass(), nrl.getClass());
            IntegerVariable nrlv = (IntegerVariable) nrl;
            Assertions.assertEquals(orlv.getName(), nrlv.getName());

            Expression nrr = nr.getRightOperand();
            Assertions.assertEquals(or.getRightOperand().getClass(), nrr.getClass());
            IntegerVariable nrrv = (IntegerVariable) nrr;
            Assertions.assertEquals(orrv.getName(), nrrv.getName());

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesCombinationExists() {
        visitMatchClass(CombinationExists.class);
    }

    @Test
    public void copiesFilterOperation() {
        visitListOperationExpression(FilterOperation.class);
    }

    @Test
    public void copiesFirst() {
        visitAggregationOperationExpression(First.class, 0);
    }

    @Test
    public void copiesGetItem() {
        visitAggregationOperationExpression(GetItem.class, 1);
    }

    @Test
    public void copiesHasItem() {
        visitAggregationOperationExpression(HasItem.class, 1);
    }

    @Test
    public void copiesInsideCombination() {
        visitMatchClass(InsideCombination.class);
    }

    @Test
    public void copiesInsideExistsCombination() {
        visitMatchClass(InsideExistsCombination.class);
    }

    @Test
    public void copiesIsEmpty() {
        visitAggregationOperationExpression(IsEmpty.class, 0);
    }

    @Test
    public void copiesItemPosition() {
        visitAggregationOperationExpression(ItemPosition.class, 0);
    }

    @Test
    public void copiesKeysOperation() {
        visitListOperationExpression(KeysOperation.class);
    }

    @Test
    public void copiesLast() {
        visitAggregationOperationExpression(Last.class, 0);
    }

    @Test
    public void copiesMapOperation() {
        visitListOperationExpression(MapOperation.class);
    }

    @Test
    public void copiesMatch() {
        visitMatchClass(Match.class);
    }

    @Test
    public void copiesMiddlesOperation() {
        visitListOperationExpression(MiddlesOperation.class);
    }

    @Test
    public void copiesNotEmpty() {
        visitAggregationOperationExpression(NotEmpty.class, 0);
    }

    @Test
    public void copiesPairOperation() {
        visitAggregationOperationExpression(PairOperation.class, 2);
    }

    @Test
    public void copiesSizeOperation() {
        visitAggregationOperationExpression(SizeOperation.class, 0);
    }

    @Test
    public void copiesSortOperation() {
        visitListOperationExpression(SortOperation.class);
    }

    @Test
    public void copiesTripleOperation() {
        visitAggregationOperationExpression(TripleOperation.class, 3);
    }

    @Test
    public void copiesValuesOperation() {
        visitListOperationExpression(ValuesOperation.class);
    }

    private <T extends LogicalOperationExpression> void visitLogicalOperationExpression(Class<T> clazz, boolean rightOnly) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();

            BooleanVariable ol = new BooleanVariable("A");
            if (!rightOnly) {
                o.setLeftOperand(ol);
            }
            BooleanVariable or = new BooleanVariable("B");
            o.setRightOperand(or);

            Expression ne = o.accept(v);
            Assertions.assertNotEquals(o, ne);
            Assertions.assertEquals(o.getClass(), ne.getClass());

            T n = clazz.cast(ne);

            if (!rightOnly) {
                Expression nle = n.getLeftOperand();
                Assertions.assertEquals(ol.getClass(), nle.getClass());
                BooleanVariable nl = (BooleanVariable) nle;
                Assertions.assertEquals(ol.getName(), nl.getName());
            }

            Expression nre = n.getRightOperand();
            Assertions.assertEquals(or.getClass(), nre.getClass());
            BooleanVariable nr = (BooleanVariable) nre;
            Assertions.assertEquals(or.getName(), nr.getName());

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    private <T extends LogicalOperationExpression> void visitLogicalOperationExpression(Class<T> clazz) {
        visitLogicalOperationExpression(clazz, false);
    }

    @Test
    public void copiesAnd() {
        visitLogicalOperationExpression(And.class);
    }

    @Test
    public void copiesImplies() {
        visitLogicalOperationExpression(Implies.class);
    }

    @Test
    public void copiesNot() {
        visitLogicalOperationExpression(Not.class, true);
    }

    @Test
    public void copiesOr() {
        visitLogicalOperationExpression(OR.class);
    }

    private <E extends ChainOperationExpression, L extends VariableExpression<?>, R extends VariableExpression<?>> void visitChainOperationExpression(Class<E> expressionClass, Class<L> leftVariableClass, Class<R> rightVariableClass, int rightOperandSize) {
        // precondition on rightVariableClass and rightOperandSize
        Assertions.assertTrue(
                !(rightVariableClass == null) && rightOperandSize > 0 || rightVariableClass == null && rightOperandSize == 0,
                "Precondition violated: rightVariableClass=" + rightVariableClass + "; rightOperandSize=" + rightOperandSize
        );

        try {
            E o = expressionClass.getDeclaredConstructor().newInstance();

            L ol = leftVariableClass.getDeclaredConstructor(String.class).newInstance("T");
            o.setLeftOperand(ol);
            Assertions.assertEquals(leftVariableClass, o.getLeftOperand().getClass());

            if (rightOperandSize > 0) {
                List<Expression> orl = new ArrayList<Expression>();
                for (int i = 0; i < rightOperandSize; i++) {
                    R or = rightVariableClass.getDeclaredConstructor(String.class).newInstance("A" + i);
                    Assertions.assertEquals(rightVariableClass, or.getClass());
                    orl.add(or);
                    o.setRightListOperand(orl);
                }
                Assertions.assertEquals(rightOperandSize, orl.size());
            }

            Expression ne = o.accept(v);
            Assertions.assertEquals(o.getClass(), ne.getClass());

            E n = expressionClass.cast(ne);

            Expression nlo = n.getLeftOperand();
            Assertions.assertEquals(leftVariableClass, n.getLeftOperand().getClass());
            Assertions.assertEquals(ol.getClass(), nlo.getClass());
            L nl = leftVariableClass.cast(nlo);
            Assertions.assertEquals(ol.getName(), nl.getName());

            List<Expression> nrl = n.getRightListOperand();
            List<Expression> orl = o.getRightListOperand();
            Assertions.assertEquals(orl.size(), nrl.size());

            if (rightOperandSize > 0) {
                Assertions.assertEquals(rightOperandSize, nrl.size());
                for (int i = 0; i < rightOperandSize; i++) {
                    Expression nre = nrl.get(i);
                    Expression ore = orl.get(i);
                    Assertions.assertEquals(rightVariableClass, nre.getClass());
                    Assertions.assertEquals(ore.getClass(), nre.getClass());

                    R nr = rightVariableClass.cast(nre);
                    R or = rightVariableClass.cast(ore);
                    Assertions.assertEquals(or.getName(), nr.getName());
                }
            }

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesAddDays() {
        visitChainOperationExpression(AddDays.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesAddMonths() {
        visitChainOperationExpression(AddMonths.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesAddYears() {
        visitChainOperationExpression(AddYears.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesAppend() {
        visitChainOperationExpression(Append.class, StringVariable.class, StringVariable.class, 1);
    }

    @Test
    public void copiesContains() {
        visitChainOperationExpression(Contains.class, StringVariable.class, StringVariable.class, 1);
    }

    @Test
    public void copiesEndsWith() {
        visitChainOperationExpression(EndsWith.class, StringVariable.class, StringVariable.class, 1);
    }

    @Test
    public void copiesGetYear() {
        visitChainOperationExpression(GetYear.class, DateTimeVariable.class, null, 0);
    }

    @Test
    public void copiesLength() {
        visitChainOperationExpression(Length.class, StringVariable.class, null, 0);
    }

    @Test
    public void copiesPrepend() {
        visitChainOperationExpression(Prepend.class, StringVariable.class, StringVariable.class, 1);
    }

    @Test
    public void copiesSetDay() {
        visitChainOperationExpression(SetDay.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesSetMonth() {
        visitChainOperationExpression(SetMonth.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesSetYear() {
        visitChainOperationExpression(SetYear.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesStartsWith() {
        visitChainOperationExpression(StartsWith.class, StringVariable.class, StringVariable.class, 1);
    }

    @Test
    public void copiesSubDays() {
        visitChainOperationExpression(SubDays.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesSubMonths() {
        visitChainOperationExpression(SubMonths.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesSubYears() {
        visitChainOperationExpression(SubYears.class, DateTimeVariable.class, DateTimeVariable.class, 1);
    }

    @Test
    public void copiesSubstring() {
        visitChainOperationExpression(Substring.class, StringVariable.class, IntegerVariable.class, 2);
    }

    @Test
    public void copiesToBoolean() {
        visitChainOperationExpression(ToBoolean.class, StringVariable.class, null, 0);
    }

    @Test
    public void copiesToDate() {
        visitChainOperationExpression(ToDate.class, StringVariable.class, null, 0);
    }

    @Test
    public void copiesToInteger() {
        visitChainOperationExpression(ToInteger.class, StringVariable.class, null, 0);
    }

    @Test
    public void copiesToKey() {
        visitChainOperationExpression(ToKey.class, PairVariable.class, null, 0);
    }

    @Test
    public void copiesToLeft() {
        visitChainOperationExpression(ToLeft.class, TripleVariable.class, null, 0);
    }

    @Test
    public void copiesToMiddle() {
        visitChainOperationExpression(ToMiddle.class, TripleVariable.class, null, 0);
    }

    @Test
    public void copiesToPair() {
        visitChainOperationExpression(ToPair.class, StringVariable.class, null, 0);
    }

    @Test
    public void copiesToRight() {
        visitChainOperationExpression(ToRight.class, TripleVariable.class, null,0);
    }

    @Test
    public void copiesToString() {
        visitChainOperationExpression(ToString.class, DateTimeVariable.class, null, 0);
    }

    @Test
    public void copiesToTriple() {
        visitChainOperationExpression(ToTriple.class, StringVariable.class, null, 0);
    }

    @Test
    public void copiesToValue() {
        visitChainOperationExpression(ToValue.class, PairVariable.class, null, 0);
    }

    @Test
    public void copiesTrim() {
        visitChainOperationExpression(Trim.class, StringVariable.class, null,0);
    }

    private <T extends RelationalOperationExpression> void visitPairRelationalOperationExpression(Class<T> clazz) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();
            IntegerVariable ol = new IntegerVariable("L");
            o.setLeftOperand(ol);
            IntegerVariable or = new IntegerVariable("R");
            o.setRightOperand(or);

            Expression ne = o.accept(v);
            Assertions.assertEquals(o.getClass(), ne.getClass());
            T n = clazz.cast(ne);

            Expression nle = n.getLeftOperand();
            Assertions.assertEquals(ol.getClass(), nle.getClass());
            IntegerVariable nl = (IntegerVariable) nle;
            Assertions.assertEquals(ol.getName(), nl.getName());

            Expression nre = n.getRightOperand();
            Assertions.assertEquals(or.getClass(), nre.getClass());
            IntegerVariable nr = (IntegerVariable) nre;
            Assertions.assertEquals(or.getName(), nr.getName());

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    private <T extends RelationalOperationExpression> void visitListRelationalOperationExpression(Class<T> clazz) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();
            IntegerVariable ol = new IntegerVariable("V");
            o.setLeftOperand(ol);

            ListLiteral orl = new ListLiteral(
                    List.of(
                            new IntegerLiteral(1),
                            new IntegerLiteral(10)
                    ),
                    IntegerType.class
            );
            o.setRightOperand(orl);

            Expression ne = o.accept(v);
            Assertions.assertEquals(o.getClass(), ne.getClass());
            T n = clazz.cast(ne);

            Expression nle = n.getLeftOperand();
            Assertions.assertEquals(ol.getClass(), nle.getClass());
            IntegerVariable nl = (IntegerVariable) nle;
            Assertions.assertEquals(ol.getName(), nl.getName());

            Expression nre = n.getRightOperand();
            compareListLiterals(orl, nre, IntegerLiteral.class);

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesBetween() {
        visitListRelationalOperationExpression(Between.class);
    }

    @Test
    public void copiesEquals() {
        visitPairRelationalOperationExpression(Equals.class);
    }

    @Test
    public void copiesGreaterEqual() {
        visitPairRelationalOperationExpression(GreaterEqual.class);
    }

    @Test
    public void copiesGreaterThan() {
        visitPairRelationalOperationExpression(GreaterThan.class);
    }

    @Test
    public void copiesIn() {
        visitListRelationalOperationExpression(In.class);
    }

    @Test
    public void copiesLessEqual() {
        visitPairRelationalOperationExpression(LessEqual.class);
    }

    @Test
    public void copiesLessThan() {
        visitPairRelationalOperationExpression(LessThan.class);
    }

    @Test
    public void copiesNotEquals() {
        visitPairRelationalOperationExpression(NotEquals.class);
    }

    @Test
    public void copiesNotIn() {
        visitListRelationalOperationExpression(NotIn.class);
    }

    private <T extends OperationExpression> void visitOperationExpression(Class<T> clazz) {
        try {
            T o = clazz.getDeclaredConstructor().newInstance();

            Expression ne = o.accept(v);
            Assertions.assertEquals(o.getClass(), ne.getClass());
            T n = clazz.cast(ne);

            Assertions.assertEquals(o.toString(), n.toString());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesDateOperation() {
        visitOperationExpression(DateOperation.class);
    }

    @Test
    public void copiesDateTimeOperation() {
        visitOperationExpression(DateTimeOperation.class);
    }

    private <T extends OperationExpression> T visitDefLetOperation(T o) {
        String one = "self.V : IntegerType";
        NamedExpression ol = new NamedExpression(one);
        o.setLeftOperand(ol);

        Expression ne = o.accept(v);
        Assertions.assertEquals(o.getClass(), ne.getClass());
        @SuppressWarnings("unchecked") T n = (T) ne;
        Assertions.assertEquals(ol.getClass(), n.getLeftOperand().getClass());

        NamedExpression nl = (NamedExpression) n.getLeftOperand();
        Assertions.assertEquals(one, nl.getName());

        return n;
    }

    @Test
    public void copiesDefOperation() {
        DefOperation o = new DefOperation();
        DefOperation n = visitDefLetOperation(o);
        Assertions.assertEquals(o.toString(), n.toString());
    }

    @Test
    public void copiesExpressionSeparator() {
        BooleanVariable ol = new BooleanVariable("B", true);
        StringVariable or = new StringVariable("S", "val");
        ExpressionSeparator o = new ExpressionSeparator();
        o.setLeftOperand(ol);
        o.setRightOperand(or);

        Expression ne = o.accept(v);
        Assertions.assertEquals(o.getClass(), ne.getClass());
        ExpressionSeparator n = (ExpressionSeparator) ne;

        Expression nle = n.getLeftOperand();
        Assertions.assertEquals(ol.getClass(), nle.getClass());
        BooleanVariable nl = (BooleanVariable) nle;
        Assertions.assertEquals(ol.getName(), nl.getName());
        Assertions.assertEquals(ol.getValue(), nl.getValue());
        Assertions.assertEquals(ol.getType(), nl.getType());

        Expression nre = n.getRightOperand();
        Assertions.assertEquals(or.getClass(), nre.getClass());
        StringVariable nr = (StringVariable) nre;
        Assertions.assertEquals(or.getName(), nr.getName());
        Assertions.assertEquals(or.getValue(), nr.getValue());
        Assertions.assertEquals(or.getType(), nr.getType());

        Assertions.assertEquals(o.toString(), n.toString());
    }

    @Test
    public void copiesAllMatch() {
        visitIterationOperationExpression(new AllMatch());
    }

    @Test
    public void copiesAnyMatch() {
        visitIterationOperationExpression(new AnyMatch());
    }

    @Test
    public void copiesNoneMatch() {
        visitIterationOperationExpression(new NoneMatch());
    }

    @Test
    public void copiesCollect() {
        visitIterationOperationExpression(new Collect());
    }

    private String trimCollapseWhiteSpace(String s) {
        return s.trim().replaceAll("\\s+", " ");
    }

    private <T extends Function> void visitFunction(Class<T> clazz) {
        try {
            T f = clazz.getDeclaredConstructor().newInstance();

            FunctionExpression fe = new FunctionExpression("Func1", null);
            fe.addParameter(new NamedExpression("S1"));
            fe.addParameter(new NamedExpression("I1"));
            f.setLeftOperand(fe);

            Expression e = f.accept(v);

            Assertions.assertEquals(f.getClass(), e.getClass());
            Function fn = (Function) e;

            Assertions.assertEquals(f.getOperationType(), fn.getOperationType());
            Assertions.assertEquals(f.getDataTypeExpression(), fn.getDataTypeExpression());
            Assertions.assertEquals(f.getLeftOperand().getClass(), fn.getLeftOperand().getClass());
            Assertions.assertNull(f.getRightOperand());
            Assertions.assertNull(fn.getRightOperand());

            FunctionExpression fne = (FunctionExpression) fn.getLeftOperand();
            Assertions.assertEquals(fe.name.toString(), fne.name.toString());
            Assertions.assertEquals(fe.getParameters().size(), fne.getParameters().size());
            for (int i = 0; i < fe.getParameters().size(); i++) {
                Assertions.assertEquals(fe.getParameters().get(i).toString(), fne.getParameters().get(i).toString());
            }

            Assertions.assertEquals(f.toString(), trimCollapseWhiteSpace(fn.toString()));
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void copiesFunction() {
        visitFunction(Function.class);
    }

    @Test
    public void copiesInvoke() {
        visitFunction(Invoke.class);
    }

    @Test
    public void copiesLeftPriority() {
        visitOperationExpression(LeftPriority.class);
    }

    @Test
    public void copiesLetOperation() {
        LetOperation o = new LetOperation();

        LetOperation n = visitDefLetOperation(o);

        VariableExpression<?> ove = o.getVariableExpression();

        Assertions.assertEquals("V", ove.getName());
        Assertions.assertEquals(IntegerType.class, ove.getType());
        Assertions.assertEquals("tmp", ove.getOperandType());

        VariableExpression<?> nve = n.getVariableExpression();
        Assertions.assertEquals(ove.getName(), nve.getName());
        Assertions.assertEquals(ove.getType(), nve.getType());
        Assertions.assertEquals(ove.getOperandType(), nve.getOperandType());

        Assertions.assertEquals(o.toString(), n.toString());
    }

    @Test
    public void copiesPrintOperation() {
        PrintOperation o = new PrintOperation();
        IntegerVariable ol = new IntegerVariable("I");
        o.setLeftOperand(ol);

        Expression ne = o.accept(v);
        Assertions.assertEquals(o.getClass(), ne.getClass());

        PrintOperation n = (PrintOperation) ne;
        Expression nle = n.getLeftOperand();
        Assertions.assertEquals(ol.getClass(), nle.getClass());
        IntegerVariable nl = (IntegerVariable) nle;
        Assertions.assertEquals(ol.getName(), nl.getName());

        Assertions.assertEquals(o.toString(), n.toString());
    }

    @Test
    public void copiesRightPriority() {
        visitOperationExpression(RightPriority.class);
    }

    @Test
    public void copiesToday() {
        visitOperationExpression(Today.class);
    }

    @Test
    void copiesDecimalType() {
        visitDataTypeExpression(DecimalType.class);
    }

    @Test
    void copiesDecimalLiteralWithoutLosingScale() {
        visitLiteralExpression(new DecimalLiteral(new BigDecimal("12.3400")));
    }

    @Test
    void copiesDecimalVariable() {
        visitVariableExpression(new DecimalVariable("amount", new BigDecimal("19.95")));
    }
}
