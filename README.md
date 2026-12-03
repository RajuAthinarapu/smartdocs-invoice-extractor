# Smart Invoice: Raju Athinarapu

## The problem, in my words

A council accounts team receives supplier invoices as PDFs and scans. Re-keying the details is slow and can introduce mistakes, including accidental duplicate processing. This application reads invoice documents, extracts common fields, checks basic business rules and gives a clerk a review screen. It does not approve payments or connect to a payment system.

## Questions I asked (and the answers), and questions I'd still ask

Questions to ask the council:
1. Which invoice formats, languages and supplier layouts are most common?
2. Are PDFs normally text-based, scanned, or both?
3. Which fields are mandatory for the council's payment process?
4. Which currency, tax rules, rounding rules and date formats should be supported?
5. What defines a duplicate: supplier ID + invoice number, purchase order, amount, or another key?
6. Should a duplicate be blocked, warned about, or sent to a separate approval queue?
7. What confidence threshold is acceptable, and who is allowed to override a warning?
8. How long must original files and audit records be retained?
9. What identity, access control, encryption, hosting and data-residency requirements apply?
10. Does the council permit third-party AI services to process confidential supplier invoices?

Answers were not provided in the challenge. I therefore used the assumptions below and kept the first version local.

## Assumptions I made

- The first version supports English invoices in PDF, PNG, JPG and TIFF formats.
- Text-based PDFs are read using Apache PDFBox.
- Scanned PDFs and image files use locally installed Tesseract OCR. OCR is optional and requires a local Tesseract installation; no cloud token is used.
- The initial field extractor uses labelled text patterns. It is a transparent starter implementation, not a generative AI model. Different supplier layouts may need additional patterns.
- Duplicate detection uses a normalized vendor name plus invoice number. This is a warning, not proof of fraud or a universal duplicate definition.
- Subtotal + tax should equal total within 0.01. This is a configurable starter rule and must be confirmed with the council.
- Missing or inconsistent information is sent to human review.
- A clerk's “Mark as reviewed” action is not payment approval.
- SQL Server is the local database. The connection settings are supplied through environment variables or `application.properties`.

## What I built and how to run it

### Technology

- Java 24
- Spring Boot 3.5.7
- Spring MVC and Thymeleaf (server-rendered UI; no separate frontend app)
- Spring Data JPA / Hibernate
- Microsoft SQL Server JDBC driver
- Apache PDFBox
- Tesseract OCR (optional local executable)
- Maven

### Prerequisites

1. Install JDK 24 and configure `JAVA_HOME`.
2. Install IntelliJ IDEA (Maven support is sufficient).
3. Install Microsoft SQL Server and SQL Server Management Studio (SSMS).
4. Create a database named `SmartInvoiceDB`.
5. For scanned documents, install Tesseract OCR and add it to PATH, or configure `TESSERACT_PATH`.

### Database setup

Run this in SSMS:

```sql
CREATE DATABASE SmartInvoiceDB;
GO
```

Use a SQL Server login that has permission to connect to this database and create/update tables. Update the username and password in `src/main/resources/application.properties`, or set `DB_USERNAME` and `DB_PASSWORD` environment variables. Do not commit credentials.

The default JDBC URL uses local SQL Server port 1433 and `trustServerCertificate=true` for local development only. Use a properly trusted certificate in production.

### Run in IntelliJ

1. Extract the ZIP file.
2. IntelliJ → Open → choose the `SmartInvoice` folder (the folder containing `pom.xml`).
3. Set Project SDK and Maven importer JDK to Java 24.
4. Wait for Maven to download dependencies.
5. Check SQL Server is running and `SmartInvoiceDB` exists.
6. Update the database credentials.
7. Run `SmartInvoiceApplication.java`.
8. Open `http://localhost:8080`.

Alternatively, from a terminal in the project folder:

```bash
mvn spring-boot:run
```

Build the application:

```bash
mvn clean package
```

### OCR setup (optional)

- Text PDFs work without Tesseract.
- For scanned PDFs and image uploads, install Tesseract OCR with the English language data.
- Verify the command works by running `tesseract --version` in a terminal.
- If it is not on PATH, set `TESSERACT_PATH` to the full executable path.
- Set `OCR_ENABLED=false` if OCR is not installed. Scanned files then cannot be processed.

### How to use

1. Open the dashboard.
2. Choose Upload invoice.
3. Upload a PDF or supported image.
4. Review the extracted fields and any validation reasons.
5. Correct values if needed and save corrections.
6. Mark as reviewed only after checking the source invoice, or reject it.
7. Return to the dashboard to view invoice history.

### Main application flow

Browser → `InvoiceController` → `InvoiceService` → `DocumentService` → `InvoiceExtractionService` → `ValidationService` → `InvoiceRepository` → SQL Server. Thymeleaf renders the dashboard and invoice review pages.

## How I checked it works

See `VERIFICATION_LOG.md` for the manual test plan and sample invoice cases. Six synthetic PDF fixtures are included in `sample-invoices/` and can be uploaded directly. Six synthetic PDF fixtures are included in `sample-invoices/` and can be uploaded directly. Tests are performed through the browser and Postman; this starter project intentionally does not include JUnit or Mockito.

## How I used AI tools

I used ChatGPT as a development assistant to plan the architecture, generate a first implementation, explain code and prepare documentation. I reviewed the generated code and am responsible for validating, running and explaining the submitted application. I will update this section with the actual time spent and any changes made after local testing.

## What I'd do next with more time

- Add a real AI extraction provider behind a configurable interface, with a local-only mode and explicit data privacy controls.
- Improve line-item extraction and support supplier-specific templates.
- Add confidence scores backed by measured field-level accuracy; do not treat heuristic confidence as calibrated probability.
- Add authentication, role-based access, audit history and secure file retention.
- Add database migrations, concurrency-safe duplicate constraints and integration tests.
- Add malware scanning, file content validation, encryption and production deployment hardening.

## Demo: To be added

Record a 3–5 minute walkthrough showing upload, extraction, validation, correction, duplicate detection and the dashboard. Do not show real confidential supplier documents.
