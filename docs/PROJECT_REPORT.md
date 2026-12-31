# PROJECT REPORT
## MEDICARE – SMART HEALTHCARE MANAGEMENT SYSTEM

**Submitted in partial fulfillment of the requirements for the 3rd Semester Java Micro-Project**  
**Department of Information Science and Engineering (ISE)**  
**Adichunchanagiri Institute of Technology (AIT), Chikkamagaluru**  
**Visvesvaraya Technological University (VTU), Belagavi**

---

### 1. Abstract
**MEDICARE – Smart Healthcare Management System** is an academic desktop application engineered using **Java 17**, **Java Swing**, **FlatLaf**, **JDBC**, **MySQL 8.x**, and **Apache Maven**. The system digitizes outpatient hospital workflows across three role-based workspaces (**Patient**, **Doctor**, and **Administrator**). Key capabilities include cryptographic user authentication, patient registration and profile management, interactive calendar-based appointment scheduling with conflict prevention, doctor availability management, consultation diagnosis/prescription recording, itemized billing with tax calculation, payment tracking, and downloadable/printable tax invoices.

> *Disclaimer: This system is designed exclusively as an academic demonstration of Core Java and Object-Oriented Programming concepts using synthetic demonstration data. It is not a clinically validated medical platform.*

---

### 2. Problem Statement & Objectives
Traditional clinic workflows relying on paper registers and disconnected spreadsheets cause scheduling overlaps, lost consultation notes, manual billing errors, and weak access control over patient data.

**Objectives:**
1. Model real-world clinical entities cleanly using Object-Oriented Programming principles (Abstraction, Inheritance, Polymorphism, Encapsulation, and Interfaces).
2. Enforce secure role-based access control (`ADMIN`, `DOCTOR`, `PATIENT`), PBKDF2 password hashing, input validation, and parameterized JDBC SQL queries.
3. Eliminate double-booking through dynamic slot computation paired with a MySQL unique active-slot constraint.
4. Provide a clean, responsive Healthcare SaaS desktop interface using custom Java2D Swing components and non-blocking `SwingWorker` background tasks.

---

### 3. System Architecture
MEDICARE adopts a **4-Layer Modular Architecture**:
1. **Presentation Layer (`com.medicare.ui.*`):** Swing frames and panels styled with FlatLaf and custom `Graphics2D` components (`RoundedPanel`, `StatCard`, `StatusBadge`, `CalendarPanel`, `MiniChartPanel`). All database calls execute via `SwingWorker` off the Event Dispatch Thread (EDT).
2. **Service & Security Layer (`com.medicare.service.*`, `com.medicare.security.*`):** Encapsulates business logic, `PasswordHasher`, `SessionContext`, `AuthorizationGuard` (role + ownership checks), `InputValidator`, `InvoiceExporter`, and `AuditLogger`.
3. **Data Access Layer (`com.medicare.dao.*`):** Generic `DAO<T, ID>` interface and abstract `BaseDAO<T>` implemented via JDBC `PreparedStatement` classes with explicit atomic transactions (`setAutoCommit(false)` / `commit()` / `rollback()`).
4. **Database Layer (`MySQL 8.4`):** 3NF normalized schema (`users`, `patients`, `doctors`, `doctor_availability`, `appointments`, `medical_records`, `bills`, `payments`).

---

### 4. Object-Oriented Programming Implementation Summary
- **Classes & Objects:** `User`, `Patient`, `Doctor`, `Admin`, `DoctorAvailability`, `Appointment`, `MedicalRecord`, `Bill`, `Payment`.
- **Encapsulation:** `private` entity attributes with validated setters (e.g., non-negative experience/fee checks in `Doctor`, precision scaling in `Bill`).
- **Inheritance & Abstraction:** `abstract class User` extended by `Patient`, `Doctor`, and `Admin`; `abstract class BaseDAO<T>`; `MedicareException` custom exception hierarchy.
- **Polymorphism:** `AuthService.login(...)` returns `User` hydrated to the matching subclass; `MainDashboardFrame` dispatches role titles and navigation modules dynamically; `RefreshableView` unifies panel reloads.
- **Interfaces:** `Identifiable`, `Authenticatable`, `Schedulable`, `Billable`, `Exportable`, `DAO<T, ID>`, `RefreshableView`.
- **Method Overloading & Overriding:** Overloaded `DoctorDAO.findDoctors(...)`, `AppointmentService.bookAppointment(...)`, and `InvoiceExporter` methods; overridden `paintComponent(Graphics)` and `User` role methods.
- **Collections, File Handling & Multithreading:** `TreeSet` for ordered available slots, `Map` for dashboard analytics, `BufferedWriter`/`Files` for audit logs and invoice exports, `SwingWorker` + `ScheduledExecutorService` for concurrent execution.

---

### 5. Database Schema Overview
The MySQL schema (`database/01_schema.sql`) consists of 8 normalized InnoDB tables:
- `users`: Central authentication accounts (`PBKDF2WithHmacSHA256` salted hashes, `role`, `is_active`).
- `patients`: Patient demographics linked 1:1 to `users`.
- `doctors`: Specialist profiles and consultation fees linked 1:1 to `users`.
- `doctor_availability`: Weekly day-wise consultation windows (`start_time`, `end_time`, `slot_duration_mins`).
- `appointments`: Bookings with a `STORED` generated column `active_slot_key` and `UNIQUE KEY` preventing active double-bookings while allowing re-booking of cancelled slots.
- `medical_records`: Diagnosis, symptoms, prescriptions, and follow-up dates linked to appointments.
- `bills`: Itemized consultation + extra charges − discount + 5% tax totals.
- `payments`: Multi-method (`CASH`, `CARD`, `UPI`, `NET_BANKING`) settlement history.

---

### 6. Module Walkthrough
1. **Authentication Module:** Split-panel login with PBKDF2 verification and Patient self-registration dialog.
2. **Patient Module:** Personalized KPI dashboard, 3-step appointment booking, appointment history & prescription viewer, cancellation, and profile/password management.
3. **Doctor Module:** Today's patient queue, live availability toggle, weekly slot schedule manager, consultation notes/prescription editor (`MedicalRecordDialog`), and status controls.
4. **Appointment Module:** Specialization & keyword filtering, custom monthly `CalendarPanel`, dynamic available slot pills, and confirmation summary.
5. **Admin Module:** Overview dashboard with 5 KPIs and Java2D bar charts, plus full Doctor, Patient, and Appointment management tables.
6. **Billing Module:** Bill generation for appointments, partial/full payment recording, payment transaction history, printable preview (`PrinterJob`), and `.TXT`/`.HTML` file export.

---

### 7. Security Implementation
- **PBKDF2-HMAC-SHA256** (`65,536` iterations, 16-byte random salt, constant-time comparison).
- **100% `PreparedStatement`** parameterized SQL queries.
- **Record Ownership Enforcement** in `AuthorizationGuard` preventing horizontal access across patient/doctor boundaries.
- **Audit Logging** recording login attempts, registrations, bookings, status updates, and financial transactions to `logs/medicare-audit.log`.

---

### 8. Conclusion & Future Scope
MEDICARE successfully unifies Core Java OOP concepts with a clean, production-structured Swing desktop interface and MySQL persistence. Future enhancements could include REST API integration for mobile patient check-in, automated email/SMS reminders, and pharmacy inventory tracking.
