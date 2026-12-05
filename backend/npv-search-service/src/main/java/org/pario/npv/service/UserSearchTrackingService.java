package org.pario.npv.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.model.UserMonthlySearchTracking;
import org.pario.npv.repository.UserMonthlySearchTrackingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;

/**
 * Service for tracking user search activity on a monthly basis.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserSearchTrackingService {

    private final UserMonthlySearchTrackingRepository trackingRepository;


    @Transactional
    public void trackSearch(String username) {
        if (username == null || username.isBlank()) {
            log.warn("Attempted to track search with null or blank username");
            return;
        }

        YearMonth currentYearMonth = YearMonth.now();
        int year = currentYearMonth.getYear();
        int month = currentYearMonth.getMonthValue();

        log.debug("Tracking search for username={}, year={}, month={}",
                  username, year, month);

        trackingRepository.findByUsernameAndYearAndMonth(username, year, month)
            .ifPresentOrElse(
                tracking -> {
                    tracking.setSearchCount(tracking.getSearchCount() + 1);
                    trackingRepository.save(tracking);
                    log.debug("Incremented search count to {} for username={}",
                              tracking.getSearchCount(), username);
                },
                () -> {
                    UserMonthlySearchTracking newTracking = UserMonthlySearchTracking.builder()
                        .username(username)
                        .year(year)
                        .month(month)
                        .searchCount(1L)
                        .build();
                    trackingRepository.save(newTracking);
                    log.info("Created new tracking record for username={}, year={}, month={}",
                             username, year, month);
                }
            );
    }


    @Transactional
    public void trackSearchAtomic(String username) {
        if (username == null || username.isBlank()) {
            log.warn("Attempted to track search with null or blank username");
            return;
        }

        YearMonth currentYearMonth = YearMonth.now();
        int year = currentYearMonth.getYear();
        int month = currentYearMonth.getMonthValue();

        int rowsUpdated = trackingRepository.incrementSearchCount(username, year, month);

        if (rowsUpdated == 0) {
            UserMonthlySearchTracking newTracking = UserMonthlySearchTracking.builder()
                .username(username)
                .year(year)
                .month(month)
                .searchCount(1L)
                .build();
            trackingRepository.save(newTracking);
            log.info("Created new tracking record for username={}, year={}, month={}",
                     username, year, month);
        } else {
            log.debug("Atomically incremented search count for username={}", username);
        }
    }

    public List<UserMonthlySearchTracking> getUserSearchHistory(String username) {
        return trackingRepository.findByUsernameOrderByYearDescMonthDesc(username);
    }

    public List<UserMonthlySearchTracking> getUserSearchHistoryForYear(String username, Integer year) {
        return trackingRepository.findByUsernameAndYearOrderByMonthDesc(username, year);
    }

    public List<UserMonthlySearchTracking> getTopSearchersForMonth(Integer year, Integer month) {
        return trackingRepository.findByYearAndMonthOrderBySearchCountDesc(year, month);
    }
}
