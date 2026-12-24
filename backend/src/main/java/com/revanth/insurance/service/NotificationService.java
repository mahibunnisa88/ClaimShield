package com.revanth.insurance.service;

import com.revanth.insurance.dto.NotificationView;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Claim and application updates create notifications by database trigger (V2__functions_and_triggers.sql). */
@Service
public class NotificationService {

    private final JdbcTemplate jdbc;

    public NotificationService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void sendToHolder(Long holderId, String message, String link) {
        jdbc.queryForList("select notify_holder(?, ?, ?)", holderId, message, link);
    }

    @Transactional(readOnly = true)
    public List<NotificationView> forUser(String username) {
        return jdbc.query("select * from notifications where username = ? order by created_at desc, id desc limit 100",
                new DataClassRowMapper<>(NotificationView.class), username);
    }

    @Transactional
    public void markAllRead(String username) {
        jdbc.update("update notifications set is_read = true where username = ? and not is_read", username);
    }
}
