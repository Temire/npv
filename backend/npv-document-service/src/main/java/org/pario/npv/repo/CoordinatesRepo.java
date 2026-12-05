package org.pario.npv.repo;

import jakarta.validation.constraints.NotNull;
import org.pario.npv.model.Coordinates;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CoordinatesRepo extends JpaRepository<Coordinates, Long> {
    List<Coordinates> findByDocumentId(@NotNull long documentId);


    @Query("SELECT DISTINCT c.documentId FROM Coordinates c")
    List<Long> findDistinctDocumentIds();
}