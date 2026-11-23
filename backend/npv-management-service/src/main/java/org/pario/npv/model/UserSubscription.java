package org.pario.npv.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDateTime;

/*
 * Created by Temire - 24/06/2024 (10:06)
 */
@Table(name = "user_subscriptions")
@Entity
@Getter
@Setter
public class UserSubscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    private long userId;
    private long subscriptionId;
    private long subscriptionCycleId;
    private Instant subscriptionStartDate;
    private Instant subscriptionEndDate;
    private boolean active;


}
