package com.revanth.insurance.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Readable unique numbers such as CLM-2026-001001, made by the PL/pgSQL function next_number. */
@Service
public class NumberService {

    private final JdbcTemplate jdbc;

    public NumberService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String next(String prefix) {
        return jdbc.queryForObject("select next_number(?)", String.class, prefix);
    }
}
