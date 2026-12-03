package com.smartdocs.invoice.service;

import com.smartdocs.invoice.model.ExtractedInvoice;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Starter local extractor. It uses labelled text patterns, not a generative AI model.
 * Real supplier layouts vary, so unknown/missing fields are deliberately left blank
 * and sent for human review rather than guessed.
 */
@Service
public class InvoiceExtractionService {
    public ExtractedInvoice extract(String text) {
        ExtractedInvoice data = new ExtractedInvoice();
        data.setVendorName(firstGroup(text,
                "(?im)^\\s*(?:vendor|supplier|from)\\s*[:#-]\\s*(.+)$",
                "(?im)^\\s*([A-Z][A-Za-z0-9 &.,'-]{2,})\\s*$"));
        data.setInvoiceNumber(firstGroup(text,
                "(?im)invoice\\s*(?:number|no|#|id)?\\s*[:#-]?\\s*([A-Z0-9/-]+)"));
        data.setInvoiceDate(parseDate(firstGroup(text,
                "(?im)invoice\\s*date\\s*[:#-]?\\s*([0-9./-]+)")));
        data.setDueDate(parseDate(firstGroup(text,
                "(?im)due\\s*date\\s*[:#-]?\\s*([0-9./-]+)")));
        data.setSubtotal(parseMoney(firstGroup(text,
                "(?im)(?:sub\\s*total|subtotal)\\s*[:₹$£€ ]*([0-9,]+(?:\\.[0-9]{1,2})?)")));
        data.setTaxAmount(parseMoney(firstGroup(text,
                "(?im)(?:tax|vat|gst)\\s*[:₹$£€ ]*([0-9,]+(?:\\.[0-9]{1,2})?)")));
        data.setTotalAmount(parseMoney(firstGroup(text,
                "(?im)(?:grand\\s*total|total\\s*due|invoice\\s*total|total)\\s*[:₹$£€ ]*([0-9,]+(?:\\.[0-9]{1,2})?)")));
        // Basic line-item pattern: description, quantity, unit price, line total.
        // This intentionally handles simple text rows only; complex tables need review.
        Pattern itemPattern = Pattern.compile(
                "(?im)^\\s*([A-Za-z][A-Za-z0-9 &.,()/-]{2,}?)\\s{2,}(\\d+(?:\\.\\d+)?)\\s{2,}([0-9,]+(?:\\.\\d{1,2})?)\\s{2,}([0-9,]+(?:\\.\\d{1,2})?)\\s*$");
        Matcher itemMatcher = itemPattern.matcher(text);
        while (itemMatcher.find()) {
            BigDecimal quantity = parseMoney(itemMatcher.group(2));
            BigDecimal unitPrice = parseMoney(itemMatcher.group(3));
            BigDecimal lineTotal = parseMoney(itemMatcher.group(4));
            if (quantity != null && unitPrice != null && lineTotal != null) {
                data.getItems().add(new ExtractedInvoice.ExtractedItem(
                        itemMatcher.group(1).trim(), quantity, unitPrice, lineTotal));
            }
        }

        data.setExtractionMethod("LOCAL_TEXT_RULES");
        return data;
    }

    private String firstGroup(String text, String... patterns) {
        for (String expression : patterns) {
            Matcher matcher = Pattern.compile(expression).matcher(text);
            if (matcher.find()) return matcher.group(1).trim();
        }
        return null;
    }

    private BigDecimal parseMoney(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return new BigDecimal(value.replace(",", "").trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        String[] formats = {"d/M/yyyy", "dd/MM/yyyy", "d-M-yyyy", "dd-MM-yyyy",
                "yyyy-MM-dd", "d.M.yyyy", "dd.MM.yyyy"};
        for (String format : formats) {
            try {
                return LocalDate.parse(value, DateTimeFormatter.ofPattern(format, Locale.ENGLISH));
            } catch (DateTimeParseException ignored) {
                // Try the next supported date format.
            }
        }
        return null;
    }
}
