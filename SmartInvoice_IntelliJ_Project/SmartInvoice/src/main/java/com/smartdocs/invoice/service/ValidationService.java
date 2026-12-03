package com.smartdocs.invoice.service;

import com.smartdocs.invoice.model.ExtractedInvoice;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Business rules are kept separate from document reading.
 * A clean result means it is ready for a clerk to review, never auto-payment.
 */
@Service
public class ValidationService {
    public List<String> validate(ExtractedInvoice data) {
        List<String> reasons = new ArrayList<>();

        if (blank(data.getVendorName())) reasons.add("Vendor name could not be identified.");
        if (blank(data.getInvoiceNumber())) reasons.add("Invoice number could not be identified.");
        if (data.getInvoiceDate() == null) reasons.add("Invoice date is missing or unreadable.");
        if (data.getTotalAmount() == null) reasons.add("Invoice total is missing or unreadable.");

        if (data.getInvoiceDate() != null && data.getDueDate() != null
                && data.getDueDate().isBefore(data.getInvoiceDate())) {
            reasons.add("Due date is earlier than invoice date.");
        }

        if (data.getSubtotal() != null && data.getTaxAmount() != null
                && data.getTotalAmount() != null) {
            BigDecimal expected = data.getSubtotal().add(data.getTaxAmount());
            if (expected.subtract(data.getTotalAmount()).abs().compareTo(new BigDecimal("0.01")) > 0) {
                reasons.add("Subtotal plus tax does not match the extracted total.");
            }
        } else {
            reasons.add("Subtotal or tax is missing; total calculation could not be verified.");
        }

        return reasons;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
