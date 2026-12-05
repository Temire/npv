package org.pario.npv.repo;

import org.pario.npv.model.GeomDatum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface GeomData extends JpaRepository<GeomDatum, Long> {

  Optional<GeomDatum> findByDocumentId(long documentId);

  boolean existsByDocumentId(long documentId);

  @Query(
          value = """
        SELECT *
        FROM geom_datum
        WHERE ST_Intersects(
            geom,
            ST_GeomFromText(:wkt, 4326)
        )
      """,
          nativeQuery = true
  )
  List<GeomDatum> findOverlapping(String wkt);

  @Modifying
  @Transactional
  @Query(
          value = """
        UPDATE geom_datum SET geom = ST_GeomFromText(:wkt, 4326) WHERE document_id = :documentId
      """,
          nativeQuery = true
  )
  void insertGeom(long documentId, String wkt);

}