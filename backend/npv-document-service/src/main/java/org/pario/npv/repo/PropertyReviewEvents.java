package org.pario.npv.repo;

import org.pario.npv.model.PropertyReviewEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PropertyReviewEvents extends JpaRepository<PropertyReviewEvent, Long> {
    List<PropertyReviewEvent> findByPropertyIdOrderByCreatedAtDesc(Long propertyId);
}
