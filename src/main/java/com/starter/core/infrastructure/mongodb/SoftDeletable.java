package com.starter.core.infrastructure.mongodb;

import java.time.Instant;

public interface SoftDeletable {
    boolean isDeleted();

    void setDeleted(boolean deleted);

    Instant getDeletedAt();

    void setDeletedAt(Instant deletedAt);

    String getDeletedBy();

    void setDeletedBy(String deletedBy);
}
