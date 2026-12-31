package org.dvare.debug;

import java.util.Set;

/** Limits affect diagnostic output only. A zero event limit disables history, listeners and logging. */
public record DebugOptions(boolean captureLog, boolean logging, Set<String> maskedLabels,
                           int maxEvents, int maxItems, int maxLength) {
    public static final DebugOptions LEGACY = new DebugOptions(true, false, Set.of(), 0, Integer.MAX_VALUE, Integer.MAX_VALUE);
    public static final DebugOptions DISABLED = new DebugOptions(false, false, Set.of(), 0, 0, 0);
    public static final DebugOptions ENABLED = new DebugOptions(true, false, Set.of(), 1000, 100, 1024);

    /** Validate limits and snapshot the masking policy before evaluation. */
    public DebugOptions {
        maskedLabels = Set.copyOf(maskedLabels);
        if (maxEvents < 0 || maxItems < 0 || maxLength < 0) {
            throw new IllegalArgumentException("Debug limits must be non-negative");
        }
    }
}
