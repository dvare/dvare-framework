package org.dvare.debug;

import org.dvare.expression.datatype.DataType;

/** A diagnostic snapshot. Position is the zero-based call offset in the rule or function declaration. */
public record DebugEvent(String label, String expression, Object value, DataType type, int position) {}
