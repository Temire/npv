package org.pario.npv.repo;

/*
 * Created by Temire - 14/05/2024 (13:16)
 */

import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.PropertyTitle;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.util.Optional;

@Repository
public interface PropertyAssets extends JpaRepository<PropertyAsset, Long>, JpaSpecificationExecutor<PropertyAsset> {
    // Custom query methods can be added if needed

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PropertyAsset p where p.id = ?1")
    Optional<PropertyAsset> findForUpdateById(Long id);


    @Query("select p from PropertyAsset p where p.userId = ?1 and p.approvalStatus = ?2")
    Page<PropertyAsset> findByUserIdAndApprovalStatus(Long userId, ApprovalStatus status, Pageable pageable);

    Page<PropertyAsset> findByUserId(Long userId, Pageable pageable);

    @Query("select p from PropertyAsset p where p.approvalStatus = ?1")
    Page<PropertyAsset> findByApprovalStatus(ApprovalStatus approvalStatus, Pageable pageable);


    @Query("select p from PropertyAsset p where p.id = ?1")
    PropertyAsset findOneById(Long aLong);

    @Query("select count(p) from PropertyAsset p")
    int countFirstBy();

    @Query("select p from PropertyAsset p where p.lgaOrProvince = ?1")
    Page<PropertyAsset> findByLga(String lgaOrProvince, Pageable pageable);

    @Query("select p from PropertyAsset p where p.city = ?1")
    Page<PropertyAsset> findByCity(String city, Pageable pageable);

    @Query("select p from PropertyAsset p where p.state = ?1")
    Page<PropertyAsset> findByState(String state, Pageable pageable);

    Page<PropertyAsset> findByCountry(String country, Pageable pageable);

    Page<PropertyAsset> findByPropertyTitle(PropertyTitle propertyTitle, Pageable pageable);

    @Query("SELECT p FROM PropertyAsset p WHERE p.approvalStatus = org.pario.npv.model.enums.ApprovalStatus.APPROVED AND " +
            "p.publicSearchConsent = true AND (:lgaOrProvince IS NULL OR p.lgaOrProvince = :lgaOrProvince) AND " +
            "(:city IS NULL OR p.city = :city) AND " +
            "(:state IS NULL OR p.state = :state) AND " +
            "(:country IS NULL OR p.country = :country) AND " +
            "(:propertyTitle IS NULL OR p.propertyTitle = :propertyTitle)")
    Page<PropertyAsset> findBySearchParams(@Param("lgaOrProvince") String lgaOrProvince,
                                           @Param("city") String city,
                                           @Param("state") String state,
                                           @Param("country") String country,
                                           @Param("propertyTitle") PropertyTitle propertyTitle,
                                           Pageable pageable);

    @Query("SELECT p FROM PropertyAsset p WHERE p.approvalStatus = :approvalStatus AND " +
            "p.publicSearchConsent = true AND (:lgaOrProvince IS NULL OR LOWER(p.lgaOrProvince) LIKE LOWER(CONCAT('%', :lgaOrProvince, '%'))) AND " +
            "(:city IS NULL OR LOWER(p.city) LIKE LOWER(CONCAT('%', :city, '%'))) AND " +
            "(:state IS NULL OR LOWER(p.state) LIKE LOWER(CONCAT('%', :state, '%'))) AND " +
            "(:country IS NULL OR LOWER(p.country) LIKE LOWER(CONCAT('%', :country, '%'))) AND " +
            "(:title IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :title, '%'))) AND " +
            "(:propertyTitle IS NULL OR p.propertyTitle = :propertyTitle)")
    Page<PropertyAsset> searchMinimalProperties(@Param("approvalStatus") ApprovalStatus approvalStatus,
                                                @Param("lgaOrProvince") String lgaOrProvince,
                                                @Param("city") String city,
                                                @Param("state") String state,
                                                @Param("country") String country,
                                                @Param("title") String title,
                                                @Param("propertyTitle") PropertyTitle propertyTitle,
                                                Pageable pageable);
}
