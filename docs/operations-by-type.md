# Operations by data type

A quick reference for Dvare Framework 4.0. Jump to the type your rule receives.

- **Values:** [Numbers](#numbers) · [Text and regex](#text-and-regex) · [Booleans](#booleans) · [Dates and times](#dates-and-times) · [Null](#null)
- **Collections:** [Lists](#lists) · [List matching](#list-matching) · [Batches](#batches)
- **Rows:** [Pairs](#pairs) · [Triples](#triples) · [Named tuples](#named-tuples)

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

## Booleans

For `BooleanType`, use `not`, `and`, `or`, `implies`, equality, or membership. Boolean results can drive `IF … THEN … ELSE … ENDIF` or `?:`.

`units >= 2 and code -> startsWith('A')` → `true`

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

## Shared operations

Use `def` to declare a temporary field, `:=` to assign it, and `;` to sequence expressions. See [Rule contexts](rule-contexts.md) for binding names and types, and [Java functions](java-functions.md) for `function` / `fun`. Use `invoke` to call a method on a value. `invoke(code#substring, 0, 1)` → `'A'`

`UnknownType` represents an unresolved type. Supply a concrete [type binding](rule-contexts.md) when the parser needs one.

## Sample orders

Single-order examples use the first row. Batch examples use all three rows in the shown order. The Java type of `price` is `BigDecimal`.

| code | units | price |
| --- | ---: | ---: |
| A12 | 3 | 10.25 |
| B34 | 1 | 20.00 |
| A12 | 2 | 15.00 |
