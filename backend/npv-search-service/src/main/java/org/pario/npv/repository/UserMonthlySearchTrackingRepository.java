package org.pario.npv.repository;

import org.pario.npv.model.UserMonthlySearchTracking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserMonthlySearchTrackingRepository extends JpaRepository<UserMonthlySearchTracking, Long> {


    Optional<UserMonthlySearchTracking> findByUsernameAndYearAndMonth(
        String username,
        Integer year,
        Integer month
    );


    List<UserMonthlySearchTracking> findByUsernameOrderByYearDescMonthDesc(String username);

    List<UserMonthlySearchTracking> findByUsernameAndYearOrderByMonthDesc(String username, Integer year);

    List<UserMonthlySearchTracking> findByYearAndMonthOrderBySearchCountDesc(
        Integer year,
        Integer month
    );

    @Modifying
    @Query("UPDATE UserMonthlySearchTracking t SET t.searchCount = t.searchCount + 1, t.lastUpdated = CURRENT_TIMESTAMP " +
           "WHERE t.username = :username AND t.year = :year AND t.month = :month")
    int incrementSearchCount(
        @Param("username") String username,
        @Param("year") Integer year,
        @Param("month") Integer month
    );
}
