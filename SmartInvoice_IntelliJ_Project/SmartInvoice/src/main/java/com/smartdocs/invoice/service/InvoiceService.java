package com.smartdocs.invoice.service;

import com.smartdocs.invoice.entity.*;
import com.smartdocs.invoice.model.ExtractedInvoice;
import com.smartdocs.invoice.repository.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.List;
import java.util.Locale;

@Service
public class InvoiceService {
    private final InvoiceRepository invoiceRepository;
    private final DocumentService documentService;
    private final InvoiceExtractionService extractionService;
    private final ValidationService validationService;

    public InvoiceService(InvoiceRepository invoiceRepository,
                          DocumentService documentService,
                          InvoiceExtractionService extractionService,
                          ValidationService validationService) {
        this.invoiceRepository = invoiceRepository;
        this.documentService = documentService;
        this.extractionService = extractionService;
        this.validationService = validationService;
    }

    @Transactional
    public Invoice uploadAndProcess(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please choose an invoice file.");
        }

        String originalName = file.getOriginalFilename() == null
                ? "invoice" : Paths.get(file.getOriginalFilename()).getFileName().toString();

        // DocumentService stores a generated safe file name and extracts text.
        String text = documentService.readText(file);
        ExtractedInvoice extracted = extractionService.extract(text);
        List<String> reasons = validationService.validate(extracted);

        String vendorKey = normalize(extracted.getVendorName());

        // Check duplicates before saving. A database unique constraint is also
        // recommended for production to protect against simultaneous uploads.
        if (!blank(vendorKey) && !blank(extracted.getInvoiceNumber())
                && invoiceRepository.findFirstByVendorKeyAndInvoiceNumberIgnoreCase(
                        vendorKey, extracted.getInvoiceNumber().trim()).isPresent()) {
            reasons.add("Possible duplicate: this vendor and invoice number already exist.");
        }

        Invoice invoice = new Invoice();
        invoice.setVendorName(extracted.getVendorName());
        invoice.setVendorKey(vendorKey);
        invoice.setInvoiceNumber(extracted.getInvoiceNumber());
        invoice.setInvoiceDate(extracted.getInvoiceDate());
        invoice.setDueDate(extracted.getDueDate());
        invoice.setSubtotal(extracted.getSubtotal());
        invoice.setTaxAmount(extracted.getTaxAmount());
        invoice.setTotalAmount(extracted.getTotalAmount());
        invoice.setOriginalFileName(originalName);
        invoice.setExtractionMethod(extracted.getExtractionMethod());
        invoice.setReviewReasons(String.join("\n", reasons));
        invoice.setStatus(reasons.isEmpty()
                ? InvoiceStatus.READY_FOR_REVIEW : InvoiceStatus.NEEDS_HUMAN_REVIEW);

        // Store the original upload separately. Its generated name is not based
        // on user input, reducing path traversal and filename collision risks.
        invoice.setStoredFilePath(document.savedFilePath());

        for (ExtractedInvoice.ExtractedItem item : extracted.getItems()) {
            invoice.addItem(new InvoiceItem(item.getDescription(), item.getQuantity(),
                    item.getUnitPrice(), item.getLineTotal()));
        }

        return invoiceRepository.save(invoice);
    }

    @Transactional(readOnly = true)
    public List<Invoice> findAll() {
        return invoiceRepository.findAll(org.springframework.data.domain.Sort
                .by(org.springframework.data.domain.Sort.Direction.DESC, "uploadedAt"));
    }

    @Transactional(readOnly = true)
    public Invoice findById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + id));
    }

    @Transactional
    public Invoice updateClerkFields(Long id, String vendor, String number,
                                     String invoiceDate, String dueDate,
                                     String subtotal, String tax, String total) {
        Invoice invoice = findById(id);
        invoice.setVendorName(vendor == null ? null : vendor.trim());
        invoice.setVendorKey(normalize(vendor));
        invoice.setInvoiceNumber(number == null ? null : number.trim());
        invoice.setInvoiceDate(parseDate(invoiceDate));
        invoice.setDueDate(parseDate(dueDate));
        invoice.setSubtotal(parseDecimal(subtotal));
        invoice.setTaxAmount(parseDecimal(tax));
        invoice.setTotalAmount(parseDecimal(total));

        ExtractedInvoice corrected = new ExtractedInvoice();
        corrected.setVendorName(invoice.getVendorName());
        corrected.setInvoiceNumber(invoice.getInvoiceNumber());
        corrected.setInvoiceDate(invoice.getInvoiceDate());
        corrected.setDueDate(invoice.getDueDate());
        corrected.setSubtotal(invoice.getSubtotal());
        corrected.setTaxAmount(invoice.getTaxAmount());
        corrected.setTotalAmount(invoice.getTotalAmount());

        List<String> reasons = validationService.validate(corrected);
        if (!blank(invoice.getVendorKey()) && !blank(invoice.getInvoiceNumber())) {
            invoiceRepository.findFirstByVendorKeyAndInvoiceNumberIgnoreCase(
                    invoice.getVendorKey(), invoice.getInvoiceNumber())
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(existing -> reasons.add("Possible duplicate: another invoice has this vendor and number."));
        }
        invoice.setReviewReasons(String.join("\n", reasons));
        invoice.setStatus(reasons.isEmpty()
                ? InvoiceStatus.READY_FOR_REVIEW : InvoiceStatus.NEEDS_HUMAN_REVIEW);
        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Invoice markReviewed(Long id) {
        Invoice invoice = findById(id);
        if (invoice.getStatus() == InvoiceStatus.NEEDS_HUMAN_REVIEW) {
            throw new IllegalStateException("Resolve the review reasons before confirming this invoice.");
        }
        invoice.setStatus(InvoiceStatus.REVIEWED);
        invoice.setClerkConfirmed(true);
        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Invoice reject(Long id) {
        Invoice invoice = findById(id);
        invoice.setStatus(InvoiceStatus.REJECTED);
        invoice.setClerkConfirmed(false);
        return invoiceRepository.save(invoice);
    }

    private String normalize(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }
    private boolean blank(String value) { return value == null || value.isBlank(); }
    private java.time.LocalDate parseDate(String value) {
        if (blank(value)) return null;
        try { return java.time.LocalDate.parse(value); }
        catch (Exception ex) { return null; }
    }
    private BigDecimal parseDecimal(String value) {
        if (blank(value)) return null;
        try { return new BigDecimal(value.trim()); }
        catch (NumberFormatException ex) { return null; }
    }
}
