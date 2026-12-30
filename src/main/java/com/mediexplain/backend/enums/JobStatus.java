package com.mediexplain.backend.enums;

/** Stored by name in {@code processing_jobs.status}. */
public enum JobStatus {
    QUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED
}
