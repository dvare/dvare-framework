# Operations by data type

Unmarked examples use Dvare Framework 4.0. Preview sections link to the framework changes required to run those rules.

- **Values:** [Numbers](#numbers) · [Text and regex](#text-and-regex) · [Booleans](#booleans) · [Dates and times](#dates-and-times) · [Null](#null)
- **Collections:** [Integer ranges](#integer-ranges) · [Lists](#lists) · [List matching](#list-matching) · [Batches](#batches)
- **Rules** · [Decisions](#decisions) · [Local variables](#local-variables) · [Functions](#functions) · [Rule inspection](#rule-inspection) · [Diagnostics](#diagnostics) · [Debugging rules](debugging.md) · [Shared operations](#shared-operations)
- **Rows:** [Pairs](#pairs) · [Triples](#triples) · [Named tuples](#named-tuples) · [Field aggregations](#field-aggregations)

Rules that use fields take their inputs from the [sample orders](#sample-orders). See the [language reference](https://dvare.github.io/#type-operations) for more examples and aliases.

## Numbers

| Type | Arithmetic | Example |
| --- | --- | --- |
| `IntegerType` | `+`, `-`, `*`, `/`, `^`, `min`, `max` | `units * 2` → `6` |
| `FloatType` | `+`, `-`, `*`, `/`, `^`, `min`, `max` | `7.5 / 2.5` → `3.0` |
| `DecimalType` | Exact `+`, `-`, `*`. Division uses DECIMAL128. | `price + ('0.75' -> toDecimal())` → `11.00` |

- **Compare any number:** `=`, `!=`, `<`, `<=`, `>`, `>=`
- **Check integer or float membership:** `in`, `notIn`, `between`
- **Transform any number:** `abs()`, `round(scale)`, `toString()`

## Text and regex

For `StringType`:

- **Inspect:** `length()`, `contains()`, `startsWith()`, `endsWith()`, `isBlank()`
- **Compare:** `=`, `!=`, `<`, `<=`, `>`, `>=`, `in`, `notIn`
- **Transform:** `trim()`, `substring()`, `append()`, `prepend()`, `replace()`, `split()`, `toUpperCase()`, `toLowerCase()`
- **Convert:** `toInteger()`, `toDecimal()`, `toBoolean()`, `toDate()`

`code -> substring(2,2) -> toInteger()` → `12`

For `RegexType`, use a pattern literal in a string comparison. `code = {A.*}` → `true`

**Preview · [PR #94](https://github.com/dvare/dvare-framework/pull/94)**

| Operation | Rule | Result |
| --- | --- | --- |
| Capitalize the first letter | `'hello world' -> capitalize()` | `'Hello world'` |
| Capitalize each word | `'hello world' -> titleCase()` | `'Hello World'` |
| Count words | `'one  two three' -> wordCount()` | `3` |
| Repeat text | `'ab' -> repeat(3)` | `'ababab'` |
| Pad to a minimum width | `'42' -> padLeft(5,'0')` | `'00042'` |
| Match a whole string | `'abc123' -> matches('[a-z]+[0-9]+')` | `true` |
| Read the prefix | `'A12-US' -> substringBefore('-')` | `'A12'` |
| Read the suffix | `'A12-US' -> substringAfter('-')` | `'US'` |

Both substring operations return the original text if the delimiter is absent. `matches` checks the entire string against a Java regex.

## Booleans

For `BooleanType`, use `not`, `and`, `or`, `implies`, equality, or membership. Boolean results can drive `IF … THEN … ELSE … ENDIF` or `?:`.

`units >= 2 and code -> startsWith('A')` → `true`

## Decisions

**Preview · [PR #96](https://github.com/dvare/dvare-framework/pull/96)**

Use `IF` for a yes-or-no decision, `CASE WHEN` for ordered conditions and `CASE value` to compare one expression with several alternatives. Both forms can assign variables. Only the selected branch runs.

These examples use `units = 3` and `code = 'A12'`.

**Choose a size with IF** → `'medium'`

```text
IF units >= 5 THEN 'large'
ELSE IF units >= 2 THEN 'medium'
ELSE 'small'
ENDIF
```

**Choose the same size with CASE WHEN** → `'medium'`

```text
CASE
  WHEN units >= 5 THEN 'large'
  WHEN units >= 2 THEN 'medium'
  ELSE 'small'
ENDCASE
```

**Choose by value** → `'priority'`

```text
CASE code
  WHEN 'A12' THEN 'priority'
  WHEN 'B34' THEN 'express'
  ELSE 'standard'
ENDCASE
```

**Choose within a branch** → `10`

```text
CASE WHEN units > 1 THEN
  CASE code WHEN 'A12' THEN 10 ELSE 5 ENDCASE
ELSE 0 ENDCASE
```

Without `ELSE`, a miss returns `false` for `IF` and `null` for `CASE`. See [IF vs CASE](https://dvare.github.io/#preview-decisions) for assignment examples.

## Dates and times

| Type | Input or constructor | Example |
| --- | --- | --- |
| `DateType` | `date(...)`, `today()`, text `toDate()` | `date(12-05-2016, dd-MM-yyyy) -> addDays(2)` → `2016-05-14` |
| `DateTimeType` | `dateTime(...)` | `dateTime(12-05-2016-15:30:00, dd-MM-yyyy-HH:mm:ss) -> getYear()` → `2016` |
| `SimpleDateType` | A legacy Java `java.util.Date` field | `legacyDate -> getYear()` → `2016` for a date in 2016 |

- **Compare:** Use equality, ordering, or `between`.
- **Shift:** `addYears()`, `addMonths()`, `addDays()`, `subYears()`, `subMonths()`, `subDays()`
- **Read or change a part:** `getYear()`, `setYear()`, `setMonth()`, `setDay()`
- **Format:** `toString()`

## Null

`NullType` represents a missing value. Check it with `isNull()` or choose a fallback with `coalesce(value, fallback)`.

`coalesce(null, 'Default')` → `'Default'`

**Preview · [PR #98](https://github.com/dvare/dvare-framework/pull/98)**

| Operation | Rule | Result |
| --- | --- | --- |
| Choose a fallback | `null ?? 5` | `5` |
| Read a nested field safely | `customer?.address?.city ?? 'Unknown'` | `'Unknown'` |
| Remove missing items | `[1,null,1,2] -> dropNulls()` | `[1, 1, 2]` |
| Check a missing value | `isNull(null)` | `true` |
| Check whitespace | `isBlank('   ')` | `true` |
| Check an empty list | `isEmpty([])` | `true` |

For the nested property example, the customer has a missing address. The fallback runs only when the left side is null.

## Integer ranges

[Preview #102](https://github.com/dvare/dvare-framework/pull/102) · Both integer endpoints are included. Ranges step by one in either direction and can contain up to 1,000,000 values.

| Operation | Rule | Result |
| --- | --- | --- |
| Use a field as the upper bound | `1..units` | `[1, 2, 3]` |
| Count down | `3..1` | `[3, 2, 1]` |
| Sum a range | `(1..100) -> sum()` | `5050` |
| Check membership | `units IN 1..3` | `true` |

## Lists

Use list operations on literals, list fields, or columns from a batch.

- **Inspect:** `size()`, `isEmpty()`, `notEmpty()`
- **Take items:** `first()`, `last()`, `take(n)`, `skip(n)`, `getItem(n)` / `getRow(n)`
- **Find items:** `hasItem(value)` / `hasRow(value)`, `itemPosition(value)`
- **Reorder or transform:** `sort()`, `sort(ASC)`, `sort(DESC)` for comparable values, plus `distinct()`, `filter`, and `map`

`[1,2,3] -> skip(1) -> take(1)` → `[2]`

Positions start at 1. `ListType` is the general list type. Use a typed list for operations that depend on the element type.

| Element type | Operations to look for | Example |
| --- | --- | --- |
| `IntegerListType`, `FloatListType` | `sum()`, `minimum()`, `maximum()`, `mean()` / `avg()`, `median()`, `mode()` | `[1,2,3] -> mean()` → `2` |
| `StringListType` | `join(separator)` combines values. String `sum()` concatenates with no separator. | `['B','A'] -> sort()` → `[A, B]` |
| `BooleanListType` | Size, positions, and membership | `[true,false] -> hasItem(false)` → `true` |
| `DateListType`, `DateTimeListType`, `SimpleDateListType` | Positions and equality-based membership | `[date(12-05-2016, dd-MM-yyyy), date(13-05-2016, dd-MM-yyyy)] -> first()` → `2016-05-12` |

Integer mean and median truncate fractions.

**Preview · [PR #95](https://github.com/dvare/dvare-framework/pull/95)**

| Operation | Rule | Result |
| --- | --- | --- |
| Find the first match | `[1,2,3] -> findFirst(x > 1)` | `2` |
| Find the last match | `[1,2,3] -> findLast(x > 1)` | `3` |
| Split by a condition | `[1,2,3] -> partition(x > 1)` | `[[2, 3], [1]]` |
| Remove one level of nesting | `[[1,2],[],[3,4]] -> flatten()` | `[1, 2, 3, 4]` |
| Reverse the order | `[1,2,3] -> reverse()` | `[3, 2, 1]` |
| Find a position | `[10,20,30] -> indexOf(20)` | `2` |
| Test a literal list | `[1,2,3] -> anyMatch(x > 2)` | `true` |
| Exclude matches | `[1,2,3] -> noneMatch(x < 0)` | `true` |

Here `x` is the current literal list item. Searches return the whole item or `null`. `indexOf` is a one-based alias for `itemPosition` and returns 0 on a miss. `partition` keeps matching items first and preserves order within each group.

## List matching

| To check… | Use |
| --- | --- |
| Whether any value is shared | `containsAny(actual, expected)` |
| Whether no values are shared | `containsNone(actual, expected)` |
| Whether all actual values are allowed | `containsOnly(actual, allowed)` or `insideComb` |
| Whether all required values exist | `containsAll(actual, required)` or `combExists` |
| Whether both lists have the same distinct values | `containsExactly(actual, expected)` or `insideExistsComb` |

`containsAny(['A','B'], ['B','C'])` → `true`. See also [`match`](https://dvare.github.io/#match) for its optional flags.

## Batches

- **Test rows:** `allMatch`, `anyMatch`, `noneMatch`
- **Collect a result per row:** `collect(row | expression)`
- **Aggregate a column:** Pipe a field into a list operation. The batch supplies the field's values in row order.

`collect(row | row.units * 2)` → `[6, 2, 4]`

`code -> distinct() -> join(', ')` → `'A12, B34'`

## Pairs

- **`PairType`:** Create with `toPair`. Read fields with `toKey()` / `getKey()` and `toValue()` / `getValue()`.
- **`PairListType`:** Build rows with `Pair`. Project with `keys()` and `values()`. Use `PairType` for a row binding in `filter` or `map`.

`toPair(code, units) -> getValue()` → `3`

`Pair(code, units) -> values()` on the batch → `[3, 1, 2]`

## Triples

- **`TripleType`:** Create with `toTriple`. Read fields with `toLeft()`, `toMiddle()`, or `toRight()` and their `get` aliases.
- **`TripleListType`:** Build rows with `Triple`. Project with `keys()`, `middles()`, or `values()`. Use `TripleType` for a row binding in `filter` or `map`.

`toTriple(code, units, price) -> toMiddle()` → `3`

`Triple(code, units, price) -> middles()` on the batch → `[3, 1, 2]`

## Named tuples

- **`TupleType`:** Create with `toTuple`. Name calculated fields with `AS` and read a field with `get('field')`.
- **`TupleListType`:** Build rows with `TupleList`. Use named fields with `filter`, `map`, `sort`, `select`, and row matching or collection. Use `keys()` and `values()` for the first or last column.

`toTuple(code, units) -> get('units')` → `3`

`TupleList(code, units) -> sort(units DESC) -> select(units)` on the batch → `[3, 2, 1]`

To get a **whole row**, use `getRow(n)`, `getItem(n)`, `first()`, or `last()`. To get a **column**, use `select(field)`. Selecting several fields returns a tuple list with those fields.

## Field aggregations

[Preview #101](https://github.com/dvare/dvare-framework/pull/101) · Use all three sample orders. Pairs and triples accept positional names such as `right` or a unique source field name. Named tuples use column names.

`minBy` and `maxBy` skip nulls and return the first winning row. `distinctBy` keeps the first row for each key. `countBy` returns rows with `key` and `count` in first-seen order. Integer means truncate the fractional part.

| Operation | Rule | Result |
| --- | --- | --- |
| Sum units | `Pair(code,units) -> sumBy(units)` | `6` |
| Average units | `Triple(code,units,price) -> meanBy(middle)` | `2` |
| Find the most expensive order | `TupleList(code,price) -> maxBy(price) -> get('code')` | `'B34'` |
| Find the smallest order | `Pair(code,units) -> minBy(right) -> getLeft()` | `'B34'` |
| Keep the first order per code | `TupleList(code,units) -> distinctBy(code) -> select(units)` | `[3, 1]` |
| Count orders per code | `TupleList(code,units) -> countBy(code) -> select(count)` | `[2, 1]` |

## Shared operations

Use `def` to declare a temporary field, `:=` to assign it, and `;` to sequence expressions. See [Rule contexts](rule-contexts.md) for binding names and types, and [Reusable functions](reusable-functions.md) for Java bindings and Dvare declarations. Use `invoke` to call a method on a value. `invoke(code#substring, 0, 1)` → `'A'`

`UnknownType` represents an unresolved type. Supply a concrete [type binding](rule-contexts.md) when the parser needs one.

## Local variables

**Preview · [PR #97](https://github.com/dvare/dvare-framework/pull/97)**

Both examples use `units = 3`.

**Reuse a calculated value** → `33`

```text
def total := units * 10;
let fee := total / 10;
total + fee
```

**Specify a local type** → `30`

```text
let total:IntegerType := units * 10;
total
```

Use `def` or `let` interchangeably. Separate statements with `;`. Each initializer runs once per evaluation and can use earlier variables. The last expression supplies the result. To change an existing variable, use `:=` without repeating the declaration.

## Functions

[Preview #100](https://github.com/dvare/dvare-framework/pull/100) · Declare typed parameters before the final expression. Each call has its own parameter values. A function can call earlier declarations. Recursive calls and forward references are unsupported.

| Operation | Rule | Result |
| --- | --- | --- |
| Double the quantity | `FUNCTION twice(n:IntegerType) n * 2 ENDFUNCTION twice(units)` | `6` |
| Calculate a fee | `FUNCTION fee(n:IntegerType) IF n >= 3 THEN 5 ELSE 10 ENDIF ENDFUNCTION fee(units)` | `5` |

### Share functions across rules

Register a function once on the configuration that compiles your rules. A declaration inside a rule stays private. Separate configurations can use different definitions of the same name. Registration accepts multiple declarations in order and leaves the previous library unchanged if any declaration fails.

```java
RuleConfiguration rules = new RuleConfiguration();
rules.registerFunction("FUNCTION fee(n:IntegerType) IF n >= 3 THEN 5 ELSE 10 ENDIF ENDFUNCTION");
RuleBinding fee = rules.compile("fee(units)", Order.class);
RuleBinding total = rules.compile("units * 20 + fee(units)", Order.class);
```

Reuse both bindings with `rules.getEvaluator().evaluate(binding, order)`.

| Input | `fee(units)` | `units * 20 + fee(units)` |
| --- | ---: | ---: |
| `units = 3` | 5 | 65 |
| `units = 1` | 10 | 30 |

## Rule inspection

[Preview #104](https://github.com/dvare/dvare-framework/pull/104) · Inspect a compiled rule without supplying order values or invoking functions. For the `twice` rule above, the parameter `n` stays local.

```java
ExpressionInfo info = expression.inspect();
info.variables();  // [units]
info.functions();  // [twice]
info.operations(); // [FUNCTION, MUL]
info.returnType(); // IntegerType
```

The result includes branches that may never run. An unresolved return type appears as `UnknownType`.

## Diagnostics

[Preview #103](https://github.com/dvare/dvare-framework/pull/103) · For the sample orders, `TupleList(code,units) -> sort(unts DESC)` fails at position 30 (counting from zero). The parser lists the available fields and suggests a close match when it is unambiguous.

> Unknown field 'unts'. Did you mean 'units'? Available fields: code, units at position 30

After correcting the field, `TupleList(code,units) -> sort(units DESC) -> select(units)` → `[3, 2, 1]`.

## Sample orders

Single-order examples use the first row. Batch examples use all three rows in the shown order. The Java type of `price` is `BigDecimal`.

| code | units | price |
| --- | ---: | ---: |
| A12 | 3 | 10.25 |
| B34 | 1 | 20.00 |
| A12 | 2 | 15.00 |
