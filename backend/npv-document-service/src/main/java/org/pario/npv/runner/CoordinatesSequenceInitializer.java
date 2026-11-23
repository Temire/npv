package org.pario.npv.runner;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Ensures Hibernate's implicit Coordinates sequence has a usable value on MySQL. */
@Component
public class CoordinatesSequenceInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public CoordinatesSequenceInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        Long nextValue = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(id), 0) + 1 FROM coordinates",
                Long.class);
        jdbcTemplate.update(
                "INSERT INTO coordinates_seq (next_val) " +
                        "SELECT ? WHERE NOT EXISTS (SELECT 1 FROM coordinates_seq)",
                nextValue);
    }
}
