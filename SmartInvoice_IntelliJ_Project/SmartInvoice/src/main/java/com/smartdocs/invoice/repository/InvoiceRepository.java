package com.smartdocs.invoice.repository;

import com.smartdocs.invoice.entity.Invoice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    // Duplicate check uses a normalized vendor name and invoice number.
    Optional<Invoice> findFirstByVendorKeyAndInvoiceNumberIgnoreCase(
            String vendorKey, String invoiceNumber);

    // Load line items with the invoice because the Thymeleaf page displays both.
    @Override
    @EntityGraph(attributePaths = "items")
    Optional<Invoice> findById(Long id);
}
