# Operator precedence in Dvare 4.0

Operators bind in this order from highest to lowest.

1. Exponentiation
2. Multiplication and division
3. Addition and subtraction
4. Comparisons and membership
5. `not`
6. `and`
7. `or`
8. `implies`

Parentheses specify grouping explicitly. Exponentiation groups from the right. Other binary operators at the same precedence group from the left.

| Rule | 4.0 result | Rule that preserves the earlier result |
| --- | --- | --- |
| `1 + 2 * 3` | `7` | `(1 + 2) * 3` returns `9` |
| `true or false and false` | `true` | `(true or false) and false` returns `false` |

Review mixed operators in saved rules during migration. Add parentheses wherever you intend the previous grouping.
