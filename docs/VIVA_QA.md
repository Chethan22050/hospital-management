# MEDICARE – VTU Viva Questions & Answers

**Project:** MEDICARE – Smart Healthcare Management System  
**Course:** 3rd Semester ISE (OOP with Java / Mini-Project) — AIT Chikkamagaluru (VTU)

---

### Core Java & OOP Concepts

**Q1. Where did you use Inheritance and Abstraction in MEDICARE?**  
**A:** `com.medicare.model.User` is an `abstract class` containing shared authentication fields (`userId`, `username`, `email`, `passwordHash`, `role`, `isActive`) and abstract contracts (`getDisplayName()`, `getDashboardSubtitle()`, `getAllowedModules()`). `Patient`, `Doctor`, and `Admin` extend `User` and implement role-specific attributes and behaviors. Similarly, `BaseDAO<T>` is an abstract class providing reusable JDBC query/update helpers for all concrete DAOs, and `MedicareException` is the base class for custom domain exceptions.

**Q2. Give a concrete example of Polymorphism in your project.**  
**A:** During login (`AuthService.login`), the method returns a base `User` reference that actually points to a `Patient`, `Doctor`, or `Admin` instance at runtime. `MainDashboardFrame` calls `currentUser.getDisplayName()`, `currentUser.getDashboardSubtitle()`, and `currentUser.getRole()`, invoking the overridden implementation of whichever subclass logged in. Likewise, all UI views implement `RefreshableView` so `refreshActiveView()` polymorphically calls `panel.refreshData()`.

**Q3. Which Interfaces did you define and why?**  
**A:**  
- `DAO<T, ID>`: Generic persistence contract (`save`, `findById`, `findAll`, `update`, `deleteById`).  
- `Authenticatable` & `Identifiable`: Account & primary-key contracts.  
- `Schedulable`: Appointment slot contract (`getAppointmentDate()`, `getAppointmentTime()`, `isActiveBooking()`).  
- `Billable`: Financial computation contract (`calculateSubtotal()`, `calculateTax()`, `calculateNetTotal()`).  
- `Exportable`: Invoice export contract implemented by `InvoiceExporter`.  
- `RefreshableView`: Common contract for reloadable Swing workspace panels.

**Q4. Differentiate Method Overloading and Method Overriding with examples from your code.**  
**A:**  
- *Method Overloading* (compile-time polymorphism, same name, different parameters in the same class): `DoctorDAO.findDoctors()`, `findDoctors(String specialization)`, and `findDoctors(String specialization, LocalDate date)`; `AppointmentService.bookAppointment(...)` with 5 vs 6 parameters; `InvoiceExporter.exportToDefaultDirectory()` vs `exportToFile(File)`.  
- *Method Overriding* (runtime polymorphism, subclass redefining superclass/interface method): `paintComponent(Graphics g)` in `RoundedPanel`, `StatCard`, `StatusBadge`, and `MiniChartPanel`; `getAllowedModules()` in `Patient`, `Doctor`, and `Admin`; `toString()`, `equals()`, and `hashCode()` in `User`.

**Q5. How is Encapsulation enforced?**  
**A:** All fields in domain models (`Patient`, `Doctor`, `Bill`, `Appointment`) and services are `private`. Access is exposed strictly through getters and setters, and setters/constructors enforce domain invariants (e.g., `Doctor.setExperienceYears` and `Doctor.setConsultationFee` reject negative numbers, and `Bill` normalizes monetary amounts to 2 decimal places using `RoundingMode.HALF_UP`).

---

### Collections, File Handling, Exception Handling & Multithreading

**Q6. Where did you use the Collections Framework?**  
**A:**  
- `List<T>` / `ArrayList<T>`: Storing table records, doctors, appointments, and bills.  
- `Set<LocalTime>` / `TreeSet<LocalTime>`: Computing ordered, duplicate-free available appointment time slots in `AppointmentService.getAvailableTimeSlots(...)`.  
- `HashSet<LocalTime>`: Fast $O(1)$ lookup of already-booked slots returned by `AppointmentDAO.findBookedSlots(...)`.  
- `Map<AppointmentStatus, Integer>` & `LinkedHashMap<String, Integer>`: Aggregating dashboard statistics and department chart counts in `AppointmentDAO` and `DashboardService`.

**Q7. How does Exception Handling work in MEDICARE?**  
**A:** Custom checked exception hierarchy (`MedicareException` → `AuthenticationException`, `ValidationException`, `SchedulingConflictException`, `DatabaseOperationException`) separates business errors from JDBC/IO internals. Resources (`Connection`, `PreparedStatement`, `ResultSet`, `BufferedWriter`) use `try-with-resources` so they always close without leaking connections, and multi-step writes wrap `conn.rollback()` inside `catch (SQLException)` blocks.

**Q8. Where is File Handling implemented?**  
**A:**  
1. `AppConfig` reads database and clinic settings from `config.properties` via `InputStream`.  
2. `AuditLogger` appends timestamped security/audit logs to `logs/medicare-audit.log` using `java.nio.file.Files` and `BufferedWriter`.  
3. `InvoiceExporter` writes downloadable `.txt` and `.html` invoices using `BufferedWriter` and `JFileChooser`.

**Q9. Why did you use Multithreading (`SwingWorker` and `ScheduledExecutorService`)?**  
**A:** In Java Swing, all UI rendering happens on the **Event Dispatch Thread (EDT)**. Executing JDBC queries directly on the EDT freezes the GUI. Using `SwingWorker<T, V>` runs database queries and invoice exports on background worker threads and safely updates Swing tables/cards in `done()` back on the EDT. `ScheduledExecutorService` runs a daemon thread for the live clock in `MainDashboardFrame`.

---

### JDBC, MySQL & Security

**Q10. How do you prevent SQL Injection?**  
**A:** Every single SQL query across all 8 DAOs uses `PreparedStatement` with `?` parameter placeholders rather than string concatenation. Input values are treated strictly as parameters by MySQL, never executable SQL syntax.

**Q11. How are passwords secured?**  
**A:** Passwords are never stored in plaintext. `PasswordHasher` uses `PBKDF2WithHmacSHA256` (`SecretKeyFactory`) with 65,536 iterations, 256-bit key length, and a unique 16-byte `SecureRandom` salt per user stored as `base64(salt):base64(hash)`. Verification uses constant-time `MessageDigest.isEqual` to resist timing attacks.

**Q12. How do you prevent double-booking of appointments?**  
**A:** Using two layers of defense:  
1. *Application layer:* `AppointmentService.bookAppointment` checks `doctor_availability` and queries `AppointmentDAO.isSlotBooked(...)`.  
2. *Database layer:* The `appointments` table defines a `STORED` generated column `active_slot_key` (`CONCAT(doctor_id, '_', appointment_date, '_', appointment_time)` when `status <> 'CANCELLED'`, else `NULL`) with a `UNIQUE KEY`. Even concurrent bookings cannot double-book an active slot, while cancelled slots automatically become available again.

**Q13. Explain Role-Based Access Control (RBAC) and record ownership in MEDICARE.**  
**A:** `SessionContext` tracks the logged-in `User`. Before executing service operations, `AuthorizationGuard` verifies both role permission (`requireRoles(...)`) and record ownership (`requirePatientAccess`, `requirePatientSelfOrAdmin`, `requireDoctorSelfOrAdmin`, `requireAppointmentAccess`). For example, a Patient cannot view or cancel another patient's appointments or bills even if they invoke a service directly.

**Q14. How did you use JDBC Transactions?**  
**A:** In `PatientDAO.save(...)`, `DoctorDAO.save(...)`, and `PaymentDAO.saveWithBillStatusUpdate(...)`, `conn.setAutoCommit(false)` ensures multi-table writes (such as inserting into `users` + `patients`, or inserting a `payment` + updating `bills.bill_status`) either all succeed via `conn.commit()` or roll back atomically via `conn.rollback()`.
