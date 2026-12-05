package org.pario.npv.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.pario.npv.model.enums.SubscriptionCycle;

@Getter
@Setter
@Entity
@Table(name = "subscription_cycle_mapping")
public class SubscriptionCycleMapping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    @JdbcTypeCode(SqlTypes.BIGINT)
    private Long id;

    private long subscriptionId;

    @Enumerated(EnumType.STRING)
    private SubscriptionCycle subscriptionCycle;
    private long amount;

    /**
     * Searches this plan/cycle grants per term. Zero means the plan carries no search
     * allowance of its own.
     */
    private long searchAllowance;

    /** Downloadable search reports this plan/cycle grants per term. */
    private long reportAllowance;

    /**
     * Maximum results a single search returns under this plan. The Board set the
     * one-time purchase at ten; recurring plans may widen it.
     */
    private long searchResultCap;
}
