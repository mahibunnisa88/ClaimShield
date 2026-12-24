package com.revanth.insurance.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Marks policies past their end date as EXPIRED, at startup and just after midnight. */
@Configuration
@EnableScheduling
public class ExpiryJob {

    private final JdbcTemplate jdbc;

    public ExpiryJob(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void atStartup() {
        expirePolicies();
    }

    @Scheduled(cron = "0 5 0 * * *")
    public void expirePolicies() {
        jdbc.execute("call expire_policies()");
    }
}
