-- ============================================================================
-- MEDICARE - Smart Healthcare Management System
-- MySQL 8.x Database Schema (3NF Normalized)
-- Academic Micro-Project | AIT Chikkamagaluru (VTU 3rd Sem ISE)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS medicare_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE medicare_db;

-- Application database user (principle of least privilege)
CREATE USER IF NOT EXISTS 'medicare_user'@'localhost' IDENTIFIED BY 'Medicare@2026';
GRANT ALL PRIVILEGES ON medicare_db.* TO 'medicare_user'@'localhost';
FLUSH PRIVILEGES;

-- Drop tables in reverse dependency order for clean re-runs
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS bills;
DROP TABLE IF EXISTS medical_records;
DROP TABLE IF EXISTS appointments;
DROP TABLE IF EXISTS doctor_availability;
DROP TABLE IF EXISTS doctors;
DROP TABLE IF EXISTS patients;
DROP TABLE IF EXISTS users;

-- 1. USERS TABLE (Authentication & Role-Based Access Control)
CREATE TABLE users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          ENUM('ADMIN', 'DOCTOR', 'PATIENT') NOT NULL,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    last_login    DATETIME     NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_users_role (role),
    INDEX idx_users_active (is_active)
) ENGINE=InnoDB;

-- 2. PATIENTS TABLE (Patient Profiles)
CREATE TABLE patients (
    patient_id        INT AUTO_INCREMENT PRIMARY KEY,
    user_id           INT          NOT NULL UNIQUE,
    full_name         VARCHAR(100) NOT NULL,
    date_of_birth     DATE         NOT NULL,
    gender            ENUM('Male', 'Female', 'Other') NOT NULL,
    blood_group       ENUM('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-') NOT NULL,
    phone             VARCHAR(15)  NOT NULL,
    address           VARCHAR(255) NOT NULL,
    emergency_contact VARCHAR(100) NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_patient_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_patient_name (full_name),
    INDEX idx_patient_phone (phone)
) ENGINE=InnoDB;

-- 3. DOCTORS TABLE (Doctor Profiles & Consultation Fee)
CREATE TABLE doctors (
    doctor_id        INT AUTO_INCREMENT PRIMARY KEY,
    user_id          INT            NOT NULL UNIQUE,
    full_name        VARCHAR(100)   NOT NULL,
    specialization   VARCHAR(80)    NOT NULL,
    qualification    VARCHAR(100)   NOT NULL,
    experience_years INT            NOT NULL CHECK (experience_years >= 0),
    phone            VARCHAR(15)    NOT NULL,
    consultation_fee DECIMAL(10, 2) NOT NULL CHECK (consultation_fee >= 0),
    room_number      VARCHAR(20)    NULL,
    is_available     BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_doctor_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_doctor_spec (specialization),
    INDEX idx_doctor_name (full_name)
) ENGINE=InnoDB;

-- 4. DOCTOR AVAILABILITY TABLE (Weekly Schedule & Slot Duration)
CREATE TABLE doctor_availability (
    availability_id    INT AUTO_INCREMENT PRIMARY KEY,
    doctor_id          INT NOT NULL,
    day_of_week        ENUM('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY') NOT NULL,
    start_time         TIME NOT NULL,
    end_time           TIME NOT NULL,
    slot_duration_mins INT  NOT NULL DEFAULT 30 CHECK (slot_duration_mins BETWEEN 10 AND 120),
    is_active          BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_avail_doctor FOREIGN KEY (doctor_id)
        REFERENCES doctors(doctor_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_avail_time CHECK (end_time > start_time),
    UNIQUE KEY uq_doctor_day (doctor_id, day_of_week)
) ENGINE=InnoDB;

-- 5. APPOINTMENTS TABLE (Bookings with DB-level Double-Booking Guard)
CREATE TABLE appointments (
    appointment_id   INT AUTO_INCREMENT PRIMARY KEY,
    booking_code     VARCHAR(25)  NOT NULL UNIQUE,
    patient_id       INT          NOT NULL,
    doctor_id        INT          NOT NULL,
    appointment_date DATE         NOT NULL,
    appointment_time TIME         NOT NULL,
    status           ENUM('PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
    reason           VARCHAR(255) NOT NULL,
    notes            TEXT         NULL,
    active_slot_key  VARCHAR(80)  GENERATED ALWAYS AS (
        CASE
            WHEN status <> 'CANCELLED' THEN CONCAT(doctor_id, '_', appointment_date, '_', appointment_time)
            ELSE NULL
        END
    ) STORED,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id)
        REFERENCES patients(patient_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_appt_doctor FOREIGN KEY (doctor_id)
        REFERENCES doctors(doctor_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    UNIQUE KEY uq_active_doctor_slot (active_slot_key),
    INDEX idx_appt_date (appointment_date),
    INDEX idx_appt_status (status),
    INDEX idx_appt_patient (patient_id, appointment_date),
    INDEX idx_appt_doctor (doctor_id, appointment_date)
) ENGINE=InnoDB;

-- 6. MEDICAL RECORDS TABLE (Consultation Diagnosis & Prescription)
CREATE TABLE medical_records (
    record_id      INT AUTO_INCREMENT PRIMARY KEY,
    appointment_id INT          NOT NULL UNIQUE,
    patient_id     INT          NOT NULL,
    doctor_id      INT          NOT NULL,
    diagnosis      VARCHAR(255) NOT NULL,
    symptoms       TEXT         NULL,
    prescription   TEXT         NOT NULL,
    follow_up_date DATE         NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_record_appt FOREIGN KEY (appointment_id)
        REFERENCES appointments(appointment_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_record_patient FOREIGN KEY (patient_id)
        REFERENCES patients(patient_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_record_doctor FOREIGN KEY (doctor_id)
        REFERENCES doctors(doctor_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_record_patient (patient_id)
) ENGINE=InnoDB;

-- 7. BILLS TABLE (Invoices Linked to Appointments)
CREATE TABLE bills (
    bill_id          INT AUTO_INCREMENT PRIMARY KEY,
    invoice_number   VARCHAR(30)    NOT NULL UNIQUE,
    appointment_id   INT            NOT NULL UNIQUE,
    patient_id       INT            NOT NULL,
    consultation_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00 CHECK (consultation_fee >= 0),
    extra_charges    DECIMAL(10, 2) NOT NULL DEFAULT 0.00 CHECK (extra_charges >= 0),
    discount_amount  DECIMAL(10, 2) NOT NULL DEFAULT 0.00 CHECK (discount_amount >= 0),
    tax_amount       DECIMAL(10, 2) NOT NULL DEFAULT 0.00 CHECK (tax_amount >= 0),
    total_amount     DECIMAL(10, 2) NOT NULL CHECK (total_amount >= 0),
    bill_status      ENUM('UNPAID', 'PARTIAL', 'PAID', 'REFUNDED') NOT NULL DEFAULT 'UNPAID',
    notes            VARCHAR(255)   NULL,
    generated_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bill_appt FOREIGN KEY (appointment_id)
        REFERENCES appointments(appointment_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_bill_patient FOREIGN KEY (patient_id)
        REFERENCES patients(patient_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_bill_status (bill_status),
    INDEX idx_bill_patient (patient_id)
) ENGINE=InnoDB;

-- 8. PAYMENTS TABLE (Payment Transactions & Audit History)
CREATE TABLE payments (
    payment_id      INT AUTO_INCREMENT PRIMARY KEY,
    bill_id         INT            NOT NULL,
    amount_paid     DECIMAL(10, 2) NOT NULL CHECK (amount_paid > 0),
    payment_method  ENUM('CASH', 'CARD', 'UPI', 'NET_BANKING') NOT NULL,
    transaction_ref VARCHAR(60)    NOT NULL UNIQUE,
    payment_date    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remarks         VARCHAR(255)   NULL,
    CONSTRAINT fk_payment_bill FOREIGN KEY (bill_id)
        REFERENCES bills(bill_id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_payment_bill (bill_id),
    INDEX idx_payment_date (payment_date)
) ENGINE=InnoDB;
