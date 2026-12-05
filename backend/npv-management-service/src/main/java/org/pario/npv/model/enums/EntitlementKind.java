package org.pario.npv.model.enums;

/** The two things a paid entitlement can be spent on. */
public enum EntitlementKind {
    /** One covered search, returning up to the entitlement's result cap. */
    SEARCH,
    /** One downloadable report of a search's results. */
    REPORT
}
