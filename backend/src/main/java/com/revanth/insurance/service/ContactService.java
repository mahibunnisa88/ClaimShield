package com.revanth.insurance.service;

import com.revanth.insurance.dto.ContactRequest;
import com.revanth.insurance.dto.ContactView;
import com.revanth.insurance.exception.ResourceNotFoundException;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Messages from the Contact us page. */
@Service
public class ContactService {

    private final JdbcTemplate jdbc;

    public ContactService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void save(ContactRequest r) {
        jdbc.update("insert into contact_messages (full_name, email, topic, message) values (?, ?, ?, ?)",
                r.fullName().trim(), r.email().trim(), r.topic(), r.message().trim());
        jdbc.queryForList("select notify_role(?, ?, ?)", "CLAIMS_OFFICER",
                "New message from " + r.fullName().trim() + ": " + r.topic() + ".", "messages");
    }

    @Transactional(readOnly = true)
    public List<ContactView> all() {
        return jdbc.query("select * from contact_messages order by (answered_by is not null), id desc limit 200",
                new DataClassRowMapper<>(ContactView.class));
    }

    @Transactional
    public void markAnswered(Long id, String username) {
        if (jdbc.update("update contact_messages set answered_by = ? where id = ?", username, id) == 0) {
            throw new ResourceNotFoundException("Message " + id + " not found");
        }
    }
}
