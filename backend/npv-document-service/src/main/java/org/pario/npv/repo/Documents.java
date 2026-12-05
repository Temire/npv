package org.pario.npv.repo;

/*
 * Created by Temire - 14/05/2024 (13:16)
 */

import org.pario.npv.model.Document;
import org.pario.npv.model.PropertyAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface Documents extends JpaRepository<Document, Long> {
    // Custom query methods can be added if needed
    List<Document> findByPropertyAssetId(@NonNull long propertyAssetId);
}