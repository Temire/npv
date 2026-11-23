package org.pario.npv.repo;


import org.pario.npv.model.Certificate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/*
 * Created by Temire - 28/08/2024 (20:18)
 */
public interface Certificates extends JpaRepository<Certificate, Long> {

    @Query("select c from Certificate c")
    Page<Certificate> findAll(Pageable pageable);

    @Query("select c from Certificate c where c.userId = ?1 order by c.id DESC")
    Page<Certificate> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    @Query("select c from Certificate c where c.certificateNo = ?1")
    Optional<Certificate> findByCertificateNo(String certificateNo);

    @Query("select c from Certificate c where c.propertyId = ?1")
    Optional<Certificate> findByPropertyId(Long propertyId);

    @Query("select (count(c) > 0) from Certificate c where c.certificateNo = ?1")
    boolean existsByCertificateNo(String certificateNo);
}
