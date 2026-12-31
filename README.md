# MEDICARE – Smart Healthcare Management System

> **Academic Java Micro-Project** | Department of Information Science & Engineering (ISE)  
> Adichunchanagiri Institute of Technology (AIT), Chikkamagaluru · Visvesvaraya Technological University (VTU)  
> *Note: This is an academic demonstration system populated with realistic synthetic data—not a clinically validated medical platform.*

---

## 1. Overview

**MEDICARE** is a desktop Healthcare SaaS management application built in **Java 17**, **Java Swing (FlatLaf + Custom Java2D)**, **JDBC**, **MySQL 8.x**, and **Maven**. It demonstrates clean Object-Oriented Programming (OOP), layered MVC/DAO architecture, cryptographic authentication, and role-based access control across three clinical personas: **Patient**, **Doctor**, and **Administrator**.

---

## 2. Core Modules & Features

| Module | Implemented Capabilities |
| :--- | :--- |
| **Authentication & Security** | Split SaaS Login, Patient Registration modal, `PBKDF2WithHmacSHA256` per-user salted hashing, `PreparedStatement` queries, `AuthorizationGuard` (RBAC + record ownership checks), file audit logs (`logs/medicare-audit.log`). |
| **Patient Module** | Patient Dashboard KPIs, Personal/Medical Profile editor + Password change, Appointment History & Medical Record/Prescription viewer, Cancel booking. |
| **Appointment Module** | 3-step booking flow: Specialization & search doctor filter, interactive monthly `CalendarPanel` highlighting working days, dynamic available time-slot picker (`TreeSet`), conflict-free double-booking prevention (Java + MySQL unique generated slot key), instant confirmation slip. |
| **Doctor Module** | Doctor Dashboard & Today's Queue, live *Accepting Appointments* toggle, Weekly Availability Schedule Manager (`MONDAY`–`SUNDAY` hours & slot intervals), Patient Details & Consultation Notes (`medical_records`: Diagnosis, Symptoms, Prescription, Follow-up), Appointment Status updates. |
| **Admin Module** | System Analytics Dashboard (KPI cards + Java2D Specialization & Status Bar Charts + Today's Schedule), Doctor CRUD, Patient CRUD, All-Appointments Management & quick booking/billing. |
| **Billing & Invoice Module** | Generate itemized appointment bills (Consultation + Lab/Extra - Discount + 5% Tax), record partial/full payments (`CASH`, `CARD`, `UPI`, `NET_BANKING`), Payment Transaction History, `InvoicePreviewDialog` with **Print (`PrinterJob`)** and **Download (`.TXT` / `.HTML`)**. |

---

## 3. Technology Stack & OOP Concepts

- **Language & Build:** Java 17, Apache Maven 3.9+
- **GUI Framework:** Java Swing + FlatLaf 3.8 + Custom Java2D (`RoundedPanel`, `StatCard`, `StatusBadge`, `CalendarPanel`, `MiniChartPanel`)
- **Database:** MySQL 8.4 + `mysql-connector-j` (JDBC Type 4 Driver)
- **Testing:** JUnit 5 (`junit-jupiter`)
- **Core Java & OOP Demonstrated:**
  - *Abstraction & Inheritance:* `abstract class User` → `Patient`, `Doctor`, `Admin`; `abstract class BaseDAO<T>`; `MedicareException` hierarchy
  - *Polymorphism:* Uniform `User` dispatch (`getDisplayName()`, `getDashboardSubtitle()`, `getAllowedModules()`), `RefreshableView` panels
  - *Interfaces:* `DAO<T, ID>`, `Authenticatable`, `Schedulable`, `Billable`, `Exportable`, `Identifiable`
  - *Encapsulation & Constructors:* Private fields with validated setters/constructors and `this`/`super` chaining
  - *Method Overloading & Overriding:* Overloaded `DoctorDAO.findDoctors(...)`, `AppointmentService.bookAppointment(...)`, `InvoiceExporter.export...`; overridden `paintComponent(Graphics)`, `toString()`, `equals()`, `hashCode()`
  - *Collections, File Handling & Multithreading:* `List`, `Map`, `TreeSet`, `BufferedWriter`/`Files` (`AuditLogger`, `InvoiceExporter`), `SwingWorker` (non-blocking DB ops), `ScheduledExecutorService` (live header clock)

---

## 4. Database Setup & Running the Project

### Step 1: Initialize MySQL Database
Run the schema and synthetic seed scripts in MySQL 8.x:
```sql
SOURCE database/01_schema.sql;
SOURCE database/02_seed_data.sql;
```
*(Default credentials configured in `src/main/resources/config.properties`: `medicare_user` / `Medicare@2026` on `localhost:3306/medicare_db`.)*

### Step 2: Build & Run Tests
```bash
mvn test
mvn package
```

### Step 3: Launch Application
```bash
java -jar target/medicare-hms-1.0.0.jar
```
Or run `com.medicare.Main` directly from Eclipse / IntelliJ IDEA.

---

## 5. Demo Login Accounts

| Role | Username | Password |
| :--- | :--- | :--- |
| **Administrator** | `admin` | `Admin@123` |
| **Doctor** | `dr.ananya` *(or `dr.rohan`, `dr.meera`, `dr.karthik`, `dr.priya`)* | `Doctor@123` |
| **Patient** | `arjun.rao` *(or `sneha.nair`, `vikram.gowda`, `divya.kulkarni`, `rahul.shetty`)* | `Patient@123` |

---

## 6. Project Documentation

- [Project Report](docs/PROJECT_REPORT.md)
- [Testing Documentation](docs/TESTING_DOC.md)
- [VTU Viva Questions & Answers](docs/VIVA_QA.md)
- [Database Schema](database/01_schema.sql) & [Demo Seed Data](database/02_seed_data.sql)
- [Module Screenshots](screenshots/)
