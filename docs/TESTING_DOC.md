# Testing Documentation
## MEDICARE – Smart Healthcare Management System

---

### 1. Testing Strategy
Verification combines **Automated JUnit 5 Unit & Integration Tests** (`mvn test`) with **Live MySQL Database Persistence Checks** and **GUI Visual Verification** across all 15 screens in `screenshots/`.

---

### 2. Automated JUnit 5 Test Suite Results
Executed via `mvn clean package` against **OpenJDK 17.0.15** and **MySQL Community Server 8.4.9**:

| Test Class | Tests Run | Failures | Errors | Skipped | Time (s) | Coverage Scope |
| :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| `AuthorizationGuardTest` | 3 | 0 | 0 | 0 | 0.127 | RBAC roles (`ADMIN`, `DOCTOR`, `PATIENT`) & horizontal patient/doctor ownership isolation |
| `BillingCalculationTest` | 1 | 0 | 0 | 0 | 0.015 | Subtotal, discount deduction, 5% tax, net total, and balance due calculation |
| `InputValidatorTest` | 2 | 0 | 0 | 0 | 0.037 | Email, 10-digit mobile, username, password strength, DOB, time range, positive amount validation |
| `MedicareIntegrationTest` | 1 | 0 | 0 | 0 | 1.982 | End-to-end MySQL JDBC workflow: login, patient registration, slot generation, booking, double-booking rejection (`SchedulingConflictException`), consultation record save, bill generation, UPI payment settlement, `.txt` invoice file export, and dashboard stats |
| `PasswordHasherTest` | 3 | 0 | 0 | 0 | 0.271 | PBKDF2-HMAC-SHA256 hashing, verification, wrong-password rejection, unique per-user salts |
| **TOTAL** | **10** | **0** | **0** | **0** | **~2.43 s** | **100% Pass (`BUILD SUCCESS`)** |

---

### 3. Functional & Security Test Cases

| TC ID | Module | Test Scenario | Expected Result | Status |
| :--- | :--- | :--- | :--- | :---: |
| **TC-01** | Authentication | Login with valid username/email & password (`admin` / `Admin@123`) | Hydrates `Admin` user, opens Admin Dashboard, writes `LOGIN_SUCCESS` audit entry | PASS |
| **TC-02** | Authentication | Login with incorrect password | Throws `AuthenticationException`, shows inline error, logs `LOGIN_FAILED` | PASS |
| **TC-03** | Patient Module | Register new patient with valid fields via `RegisterDialog` | Atomic transaction inserts `users` + `patients`, password stored salted PBKDF2 | PASS |
| **TC-04** | Appointment Module | Select Doctor → Calendar Date → Available Time Slot → Book | Creates `CONFIRMED` appointment with `APT-YYYY-NNNN` code & confirmation dialog | PASS |
| **TC-05** | Appointment Module | Attempt to book same doctor, date & time slot twice | Blocked by `AppointmentService` (`SchedulingConflictException`) and DB `UNIQUE KEY uq_active_doctor_slot` | PASS |
| **TC-06** | Doctor Module | Save diagnosis, symptoms, prescription & follow-up in `MedicalRecordDialog` | Saves `medical_records` row and transitions appointment status to `COMPLETED` | PASS |
| **TC-07** | Doctor Module | Update weekly consultation hours (`MONDAY`–`SATURDAY`) | Upserts `doctor_availability` schedule and recalculates available booking slots | PASS |
| **TC-08** | Security / RBAC | Patient attempts to view/mutate another patient's record or admin endpoint | `AuthorizationGuard` throws `AuthenticationException` | PASS |
| **TC-09** | Billing Module | Generate bill with consultation + extra charges + 5% tax & record partial/full payment | Creates `bills` + `payments` atomically and updates `bill_status` (`UNPAID` → `PARTIAL` → `PAID`) | PASS |
| **TC-10** | Billing / File I/O | Open `InvoicePreviewDialog` and export `.TXT`/`.HTML` or print via `PrinterJob` | Writes formatted invoice file via `BufferedWriter` & opens system print dialog | PASS |

---

### 4. GUI Module Visual Verification Checklist
All 15 live application views were rendered against seeded MySQL data and inspected in `screenshots/`:
- `01_login.png` & `02_patient_register.png` (Authentication)
- `03_admin_dashboard.png`, `04_admin_doctors.png`, `05_admin_patients.png`, `06_admin_appointments.png` (Admin Console)
- `07_billing_module.png`, `08_invoice_preview.png` (Billing & Invoices)
- `09_doctor_dashboard.png`, `10_doctor_appointments.png`, `11_doctor_availability.png` (Doctor Workspace)
- `12_patient_dashboard.png`, `13_patient_book_appointment.png`, `14_patient_history_records.png`, `15_patient_profile.png` (Patient Portal)
