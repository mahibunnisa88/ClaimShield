package com.revanth.insurance.config;

import com.revanth.insurance.entity.AuditRevision;
import com.revanth.insurance.security.CurrentUser;
import org.hibernate.envers.RevisionListener;

/** Stores the logged-in username on every Envers revision. */
public class UserRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        ((AuditRevision) revisionEntity).setUsername(CurrentUser.username());
    }
}
