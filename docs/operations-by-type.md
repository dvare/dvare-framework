# Operations by data type

Use this guide to choose an operation based on what your rule receives. The tables use **Dvare Framework 4.0** and show the common rule spellings. The [language reference](https://dvare.github.io/#type-operations) covers individual operations and their aliases.

The examples use the following orders when a rule refers to fields. A single-order rule uses the first row. A batch rule uses all three rows in the shown order. `price` is a Java `BigDecimal`.

| code | units | price |
| --- | ---: | ---: |
| A12 | 3 | 10.25 |
| B34 | 1 | 20.00 |
| A12 | 2 | 15.00 |

## Single values

| Dvare type | Operations | Rule example | Result |
| --- | --- | --- | --- |
| `IntegerType` | Arithmetic `+`, `-`, `*`, `/`, `^`, `min`, `max`. Comparisons `=`, `!=`, `<`, `<=`, `>`, `>=`. Membership `in`, `notIn`, `between`. Also `abs()`, `round(scale)`, `toString()`. | `units * 2` | `6` |
| `FloatType` | Same arithmetic, ordering and membership as integers. Also `abs()`, `round(scale)`, `toString()`. | `7.5 / 2.5` | `3.0` |
| `DecimalType` | Exact decimal arithmetic for `+`, `-`, `*`. Division uses DECIMAL128. Supports equality, ordering, `abs()`, `round(scale)`, and `toString()`. Construct a decimal with `toDecimal()`. | `price + ('0.75' -> toDecimal())` | `11.00` |
| `StringType` | Equality and ordering, `in`, `notIn`. Inspect with `length()`, `contains()`, `startsWith()`, `endsWith()`, `isBlank()`. Transform with `trim()`, `substring()`, `append()`, `prepend()`, `replace()`, `split()`, `toUpperCase()`, and `toLowerCase()`. Convert with `toInteger()`, `toDecimal()`, `toBoolean()`, and `toDate()`. | `code -> substring(2,2) -> toInteger()` | `12` |
| `BooleanType` | Equality, membership, logical `not`, `and`, `or`, and `implies`. Use a boolean result as the condition of `IF … THEN … ELSE … ENDIF` or `?:`. | `units >= 2 and code -> startsWith('A')` | `true` |
| `DateType` | Create with `date(...)`, `today()`, or text `toDate()`. Compare, check `between`, or use the date operations below. | `date(12-05-2016, dd-MM-yyyy) -> addDays(2)` | `2016-05-14` |
| `DateTimeType` | Create with `dateTime(...)`. Compare full timestamps, check `between`, or use the date operations below. | `dateTime(12-05-2016-15:30:00, dd-MM-yyyy-HH:mm:ss) -> getYear()` | `2016` |
| `SimpleDateType` | Legacy `java.util.Date` mapping. Supports comparison and date operations such as `getYear()`. | `legacyDate -> getYear()` with a date in 2016 | `2016` |
| `NullType` | Check with `isNull()` or supply a fallback with `coalesce(value, fallback)`. | `coalesce(null, 'Default')` | `'Default'` |
| `RegexType` | Use a pattern literal in a string comparison. | `code = {A.*}` | `true` |

The date operations include `addYears()`, `addMonths()`, `addDays()`, `subYears()`, `subMonths()`, `subDays()`, `setYear()`, `setMonth()`, `setDay()`, and `getYear()`. Use `toString()` to format dates as text. `UnknownType` represents an unresolved type and has no dedicated rule operations. Supply a concrete type using a [type binding](rule-contexts.md) when the parser needs one.

## Lists and batches

A list operation can work on a list literal, a list field, or values gathered from a batch column. Some operations require a specific element type. For example, the 4.0 numeric statistics accept integers and floats.

| Input | Operations | Rule example | Result |
| --- | --- | --- | --- |
| Lists in general | `size()`, `isEmpty()`, `notEmpty()`, `first()`, `last()`, `take(n)`, `skip(n)`, `distinct()`, `getItem(n)` / `getRow(n)`, `hasItem(value)` / `hasRow(value)`, `itemPosition(value)`. Positions start at 1. | `[1,2,3] -> skip(1) -> take(1)` | `[2]` |
| Lists of comparable values | `sort()`, `sort(ASC)`, `sort(DESC)`. | `['B','A'] -> sort()` | `[A, B]` |
| `IntegerListType`, `FloatListType` | `sum()`, `minimum()`, `maximum()`, `mean()` / `avg()`, `median()`, `mode()`. Integer mean and median truncate fractions. | `[1,2,3] -> mean()` | `2` |
| `StringListType` or text batch column | `join(separator)` combines values in order. String `sum()` also concatenates values with no separator in 4.0. | `code -> distinct() -> join(', ')` on the batch | `'A12, B34'` |
| `BooleanListType` | List size, positions, and membership checks. Use row predicates for boolean conditions over a batch. | `[true,false] -> hasItem(false)` | `true` |
| `DateListType`, `DateTimeListType`, `SimpleDateListType` | List positions and equality-based membership. Use ordering or date comparisons appropriate for the date element type. | `[date(12-05-2016, dd-MM-yyyy), date(13-05-2016, dd-MM-yyyy)] -> first()` | `2016-05-12` |
| Lists and batch columns to compare | `match`, `containsOnly`, `containsAll`, `containsExactly`, `containsAny`, `containsNone`. | `containsAny(['A','B'], ['B','C'])` | `true` |
| Batch rows and tuple lists | `allMatch`, `anyMatch`, `noneMatch`, and `collect`. Use `filter` and `map` to filter or transform list items. | `collect(row \| row.units * 2)` on the batch | `[6, 2, 4]` |

`ListType` is the general list type. Choose a typed list when the rule needs a particular element type. Use `containsOnly` to restrict allowed values, `containsAll` to require values, and `containsExactly` to enforce both conditions. Those three also accept the legacy names `insideComb`, `combExists`, and `insideExistsComb`, respectively.

## Pairs, triples, and named tuples

| Dvare type | Operations | Rule example | Result |
| --- | --- | --- | --- |
| `PairType` | Create with `toPair`. Read fields with `toKey()` / `getKey()` and `toValue()` / `getValue()`. | `toPair(code, units) -> getValue()` | `3` |
| `TripleType` | Create with `toTriple`. Read fields with `toLeft()`, `toMiddle()`, and `toRight()` or the equivalent `get` aliases. | `toTriple(code, units, price) -> toMiddle()` | `3` |
| `TupleType` | Create with `toTuple`. Name calculated fields with `AS`. Read one field with `get('field')`. | `toTuple(code, units) -> get('units')` | `3` |
| `PairListType` | Build rows with `Pair`. Use list operations, `keys()`, `values()`, or `map` or `filter` with a `PairType` row binding. | `Pair(code, units) -> values()` on the batch | `[3, 1, 2]` |
| `TripleListType` | Build rows with `Triple`. Use list operations, `keys()`, `middles()`, `values()`, or `map` or `filter` with a `TripleType` row binding. | `Triple(code, units, price) -> middles()` on the batch | `[3, 1, 2]` |
| `TupleListType` | Build rows with `TupleList`. Use named fields in `filter`, `map`, `sort`, `select`, and the matching and collection operations. Use `getRow(n)`, `first()`, or `last()` to get a whole row. Use `keys()` and `values()` to project the first or last column. | `TupleList(code, units) -> sort(units DESC) -> select(units)` on the batch | `[3, 2, 1]` |

`getItem(n)` and `getRow(n)` return the item at that position. For a row list, that item is the entire row. `select(field)` on a named tuple list returns the values of the field across the list. Selecting several fields returns a tuple list with those fields.

## Operations shared across types

Use `def` to declare a temporary field, `:=` to assign a value, and `;` to sequence expressions. [Rule contexts](rule-contexts.md) explains how names and types are bound. Use [Java functions](java-functions.md) for `function` / `fun` calls. Use `invoke` when calling a method on a value, for example `invoke(code#substring, 0, 1)` returns `'A'` for `A12`.
