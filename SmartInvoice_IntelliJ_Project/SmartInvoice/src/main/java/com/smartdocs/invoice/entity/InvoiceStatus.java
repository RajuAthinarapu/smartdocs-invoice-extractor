package com.smartdocs.invoice.entity;

/**
 * A review status is not a payment status.
 * Even a READY_FOR_REVIEW invoice still needs a clerk's decision.
 */
public enum InvoiceStatus {
    READY_FOR_REVIEW,
    NEEDS_HUMAN_REVIEW,
    REVIEWED,
    REJECTED
}
