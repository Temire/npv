package org.pario.npv.model.enums;

/** Where a paid search got to. */
public enum IssuedSearchStatus {
    /**
     * The search has been claimed for this request but its results are not stored yet.
     * A retry of the same request finishes it; it never buys a second search.
     */
    CLAIMED,
    /** Results are stored. This is the set the paid report describes. */
    ISSUED
}
