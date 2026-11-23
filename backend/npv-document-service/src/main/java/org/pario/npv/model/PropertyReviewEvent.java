package org.pario.npv.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.pario.npv.model.enums.ApprovalStatus;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@RequiredArgsConstructor
public class PropertyReviewEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long propertyId;
    private Long ownerId;
    @Enumerated(EnumType.STRING)
    private ApprovalStatus status;
    @Column(length = 2000)
    private String reason;
    private String propertyAddress;
    private LocalDateTime createdAt;
}
