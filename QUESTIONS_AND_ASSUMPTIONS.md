# Questions & Assumptions — Smart Invoice

## Questions I would ask the council

1. What invoice layouts, languages and file types arrive most often?
2. Are invoices mostly born-digital PDFs or scanned documents?
3. Which fields are mandatory before an invoice can enter the payment workflow?
4. Which currencies, tax calculations, rounding rules and date formats are valid?
5. What identifier should establish supplier identity?
6. What is the council's formal duplicate definition?
7. Should duplicate candidates be blocked or routed to an authorized reviewer?
8. What confidence and validation rules should determine human review?
9. Who can edit, review, reject and ultimately approve an invoice?
10. What audit, retention, encryption, privacy and data-residency controls apply?
11. May invoice contents be sent to an external AI provider, or must all processing remain on council infrastructure?
12. Which payment, finance or ERP system will eventually receive approved invoice data?

## Assumptions used in this prototype

- English-language PDF, PNG, JPG and TIFF files only.
- PDFBox reads text-based PDFs; local Tesseract OCR is used for image/scanned content when installed.
- A transparent, label-based Java extractor identifies common invoice fields. It is not an AI model and will not understand every layout.
- Vendor name + invoice number is the duplicate candidate key.
- Subtotal + tax = total within 0.01 is the initial arithmetic rule.
- Missing or inconsistent data always requires human review.
- The clerk must inspect the source document; “reviewed” does not mean paid.
- SQL Server is used for persistence.
- Files are stored on the application host in a local upload directory for this prototype.
- Authentication, authorization, production audit logging and payment integration are out of scope for this first version.
