package com.smartdocs.invoice.controller;

import com.smartdocs.invoice.entity.Invoice;
import com.smartdocs.invoice.service.InvoiceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class InvoiceController {
    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        var invoices = invoiceService.findAll();
        model.addAttribute("invoices", invoices);
        model.addAttribute("totalCount", invoices.size());
        model.addAttribute("reviewCount", invoices.stream()
                .filter(i -> i.getStatus().name().equals("NEEDS_HUMAN_REVIEW")).count());
        model.addAttribute("readyCount", invoices.stream()
                .filter(i -> i.getStatus().name().equals("READY_FOR_REVIEW")).count());
        return "dashboard";
    }

    @GetMapping("/invoices/upload")
    public String uploadPage() {
        return "upload";
    }

    @PostMapping("/invoices/upload")
    public String upload(@RequestParam("file") MultipartFile file,
                         RedirectAttributes redirectAttributes) {
        try {
            Invoice invoice = invoiceService.uploadAndProcess(file);
            redirectAttributes.addFlashAttribute("success",
                    "Invoice uploaded and processed. Please review the extracted information.");
            return "redirect:/invoices/" + invoice.getId();
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/invoices/upload";
        }
    }

    @GetMapping("/invoices/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("invoice", invoiceService.findById(id));
        return "invoice-details";
    }

    @PostMapping("/invoices/{id}/edit")
    public String edit(@PathVariable Long id,
                       @RequestParam(required = false) String vendorName,
                       @RequestParam(required = false) String invoiceNumber,
                       @RequestParam(required = false) String invoiceDate,
                       @RequestParam(required = false) String dueDate,
                       @RequestParam(required = false) String subtotal,
                       @RequestParam(required = false) String taxAmount,
                       @RequestParam(required = false) String totalAmount,
                       RedirectAttributes redirectAttributes) {
        try {
            invoiceService.updateClerkFields(id, vendorName, invoiceNumber, invoiceDate,
                    dueDate, subtotal, taxAmount, totalAmount);
            redirectAttributes.addFlashAttribute("success",
                    "Your corrections were saved. Check the updated verification status.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/invoices/" + id;
    }

    @PostMapping("/invoices/{id}/review")
    public String review(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            invoiceService.markReviewed(id);
            redirectAttributes.addFlashAttribute("success",
                    "Invoice marked as reviewed. This does not trigger payment.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/invoices/" + id;
    }

    @PostMapping("/invoices/{id}/reject")
    public String reject(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        invoiceService.reject(id);
        redirectAttributes.addFlashAttribute("success", "Invoice marked as rejected.");
        return "redirect:/invoices/" + id;
    }
}
