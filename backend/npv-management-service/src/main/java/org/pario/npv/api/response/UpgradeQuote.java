package org.pario.npv.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

/**
 * What an upgrade costs and what it grants, priced before the customer commits.
 *
 * <p>All money fields are in the currency minor unit.
 */
@Value
@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UpgradeQuote {

    Long currentSubscriptionId;
    long currentPlanAmount;
    long currentRemainingSearches;
    long currentRemainingReports;

    long targetSubscriptionId;
    long targetSubscriptionCycleId;
    long targetPlanAmount;
    long targetSearchAllowance;
    long targetReportAllowance;

    /** Value of the unused allowance on the current plan, deducted from the new plan price. */
    long creditApplied;

    /** New plan price after credit, surcharge excluded. */
    long planAmountPayable;

    long surcharge;

    /** What the customer is actually charged. */
    long totalPayable;
}
