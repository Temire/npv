package org.pario.npv.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Entity to track monthly search counts per user.
 * Aggregates search activity by user, year, and month.
 */
@Entity
@Table(
    name = "user_monthly_search_tracking",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"username", "year", "month"})
    },
    indexes = {
        @Index(name = "idx_username_year_month", columnList = "username, year, month"),
        @Index(name = "idx_year_month", columnList = "year, month")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserMonthlySearchTracking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, length = 255)
    private String username;

    @Column(name = "year", nullable = false)
    private Integer year;

    @Column(name = "month", nullable = false)
    private Integer month;

    @Column(name = "search_count", nullable = false)
    @Builder.Default
    private Long searchCount = 0L;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated;

    @Version
    private Long version;
}
