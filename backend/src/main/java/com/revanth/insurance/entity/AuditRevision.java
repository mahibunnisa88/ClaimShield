package com.revanth.insurance.entity;

import com.revanth.insurance.config.UserRevisionListener;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

/** Envers revision row: when a change was saved, and who made it. */
@Entity
@Table(name = "audit_revisions")
@RevisionEntity(UserRevisionListener.class)
@Getter
@Setter
public class AuditRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @RevisionNumber
    private int id;

    @RevisionTimestamp
    @Column(name = "revision_time", nullable = false)
    private long revisionTime;

    private String username;
}
