-- ============================================================================
-- MEDICARE - Smart Healthcare Management System
-- Synthetic Academic Demonstration Seed Data (Non-Clinical / Demo Only)
-- ============================================================================
-- Demo Credentials:
--   Admin   : admin       / Admin@123
--   Doctor  : dr.ananya   / Doctor@123  (also dr.rohan, dr.meera, dr.karthik, dr.priya)
--   Patient : arjun.rao   / Patient@123 (also sneha.nair, vikram.gowda, divya.kulkarni, rahul.shetty)
-- ============================================================================

USE medicare_db;

-- 1. USERS (1 Admin, 5 Doctors, 5 Patients)
INSERT INTO users (user_id, username, email, password_hash, role, is_active) VALUES
(1,  'admin',         'admin@medicare.in',         'Ya8yqMTS0pJI6G27fcuX0Q==:QF/Njxt3uqbluBAsXomKw1AMsxobXl53tTXz8dqA8pg=', 'ADMIN',   TRUE),
(2,  'dr.ananya',     'dr.ananya@medicare.in',     'uZ6+lQwygpZ850TYapbSgQ==:QNR52bILCQP3xvvx9BOIdVjvMZjSO3bL6fg6wTq+hcQ=', 'DOCTOR',  TRUE),
(3,  'dr.rohan',      'dr.rohan@medicare.in',      'a/knLxfwcZ3mGobSV77pxg==:4NNlBa8laPm7yIuhoHaQMYD/er4RE2IKJshE0hzVU7Y=', 'DOCTOR',  TRUE),
(4,  'dr.meera',      'dr.meera@medicare.in',      'xp81PB8nJomC2r67cJ3l3A==:HozBYHefjneBGNb7qD4ROFvpQGcbCJvWDoyNxbpP6xI=', 'DOCTOR',  TRUE),
(5,  'dr.karthik',    'dr.karthik@medicare.in',    '1jxs1DKUntPTY2pDX24C+Q==:bMPBqiWQJcqjRdwCzfpzD2FHOaxvmYFVsNif51ayRbs=', 'DOCTOR',  TRUE),
(6,  'dr.priya',      'dr.priya@medicare.in',      '6a/i1HYgPwCMLSA+1wsaQA==:9Z1JTN3ckNyMC0v/WbJ1CmO1PjNUACasU1emddtI8t4=', 'DOCTOR',  TRUE),
(7,  'arjun.rao',     'arjun.rao@medicare.in',     'IiDTEB9bUycK048g939CMA==:zTHaMkSFawkOk6F6N7mkbmbH2hWeNWW0zJsx4V2Znx8=', 'PATIENT', TRUE),
(8,  'sneha.nair',    'sneha.nair@medicare.in',    '5IO5l7zafIbRmhJLWZkTIQ==:z/mpnPrLpfcgvwuyUL2xba+rDSmrClrnJsnOFR/id9M=', 'PATIENT', TRUE),
(9,  'vikram.gowda',  'vikram.gowda@medicare.in',  'uapZrzRWv4oNwAT/rEEWiw==:O9ZR2wdhw4dt3/ZQq8Rioi4R2gE/J783//erFTYhkQE=', 'PATIENT', TRUE),
(10, 'divya.kulkarni','divya.kulkarni@medicare.in','6y3j1ZRWY2EtnDPHsVbuqQ==:LUzt0WI/R9kzvahKQRc6wbO0ICuxfNZHe9w8Fv+AjcA=', 'PATIENT', TRUE),
(11, 'rahul.shetty',  'rahul.shetty@medicare.in',  'y2kewgWHNHudXDh2BPwuJQ==:N0RfBblPU+ECZmJFFY+t2FKmBqgNIZEB8gJUKrHdT6o=', 'PATIENT', TRUE);

-- 2. DOCTORS
INSERT INTO doctors (doctor_id, user_id, full_name, specialization, qualification, experience_years, phone, consultation_fee, room_number, is_available) VALUES
(1, 2, 'Dr. Ananya Deshmukh', 'Cardiology',       'MBBS, MD, DM (Cardiology)', 11, '9845100101', 750.00, 'OPD-101', TRUE),
(2, 3, 'Dr. Rohan Hegde',     'General Medicine', 'MBBS, MD (Internal Med)',    8, '9845100102', 500.00, 'OPD-102', TRUE),
(3, 4, 'Dr. Meera Bhat',      'Dermatology',      'MBBS, MD (Dermatology)',     7, '9845100103', 600.00, 'OPD-104', TRUE),
(4, 5, 'Dr. Karthik Gowda',   'Orthopedics',      'MBBS, MS (Ortho)',          12, '9845100104', 700.00, 'OPD-201', TRUE),
(5, 6, 'Dr. Priya Iyer',      'Pediatrics',       'MBBS, MD (Pediatrics)',      9, '9845100105', 550.00, 'OPD-203', TRUE);

-- 3. DOCTOR AVAILABILITY (Monday - Saturday schedules)
INSERT INTO doctor_availability (doctor_id, day_of_week, start_time, end_time, slot_duration_mins, is_active) VALUES
(1, 'MONDAY',    '09:00:00', '17:00:00', 30, TRUE),
(1, 'TUESDAY',   '09:00:00', '17:00:00', 30, TRUE),
(1, 'WEDNESDAY', '09:00:00', '17:00:00', 30, TRUE),
(1, 'THURSDAY',  '09:00:00', '17:00:00', 30, TRUE),
(1, 'FRIDAY',    '09:00:00', '17:00:00', 30, TRUE),
(1, 'SATURDAY',  '09:30:00', '13:30:00', 30, TRUE),

(2, 'MONDAY',    '09:30:00', '18:00:00', 30, TRUE),
(2, 'TUESDAY',   '09:30:00', '18:00:00', 30, TRUE),
(2, 'WEDNESDAY', '09:30:00', '18:00:00', 30, TRUE),
(2, 'THURSDAY',  '09:30:00', '18:00:00', 30, TRUE),
(2, 'FRIDAY',    '09:30:00', '18:00:00', 30, TRUE),
(2, 'SATURDAY',  '09:30:00', '14:00:00', 30, TRUE),

(3, 'MONDAY',    '10:00:00', '17:00:00', 30, TRUE),
(3, 'TUESDAY',   '10:00:00', '17:00:00', 30, TRUE),
(3, 'WEDNESDAY', '10:00:00', '17:00:00', 30, TRUE),
(3, 'THURSDAY',  '10:00:00', '17:00:00', 30, TRUE),
(3, 'FRIDAY',    '10:00:00', '17:00:00', 30, TRUE),
(3, 'SATURDAY',  '10:00:00', '13:30:00', 30, TRUE),

(4, 'MONDAY',    '09:00:00', '16:30:00', 30, TRUE),
(4, 'TUESDAY',   '09:00:00', '16:30:00', 30, TRUE),
(4, 'WEDNESDAY', '09:00:00', '16:30:00', 30, TRUE),
(4, 'THURSDAY',  '09:00:00', '16:30:00', 30, TRUE),
(4, 'FRIDAY',    '09:00:00', '16:30:00', 30, TRUE),
(4, 'SATURDAY',  '09:30:00', '13:00:00', 30, TRUE),

(5, 'MONDAY',    '09:30:00', '17:30:00', 30, TRUE),
(5, 'TUESDAY',   '09:30:00', '17:30:00', 30, TRUE),
(5, 'WEDNESDAY', '09:30:00', '17:30:00', 30, TRUE),
(5, 'THURSDAY',  '09:30:00', '17:30:00', 30, TRUE),
(5, 'FRIDAY',    '09:30:00', '17:30:00', 30, TRUE),
(5, 'SATURDAY',  '10:00:00', '13:30:00', 30, TRUE);

-- 4. PATIENTS
INSERT INTO patients (patient_id, user_id, full_name, date_of_birth, gender, blood_group, phone, address, emergency_contact) VALUES
(1,  7, 'Arjun Rao',      '2003-06-18', 'Male',   'O+',  '9845200201', 'Basavanahalli, Chikkamagaluru', 'Suresh Rao - 9845200991'),
(2,  8, 'Sneha Nair',     '1998-11-04', 'Female', 'A+',  '9845200202', 'KM Road, Chikkamagaluru',       'Lakshmi Nair - 9845200992'),
(3,  9, 'Vikram Gowda',   '1991-02-25', 'Male',   'B+',  '9845200203', 'Vijayapura, Chikkamagaluru',    'Kavya Gowda - 9845200993'),
(4, 10, 'Divya Kulkarni', '2001-09-12', 'Female', 'AB+', '9845200204', 'Mallandur Road, Chikkamagaluru','Prakash Kulkarni - 9845200994'),
(5, 11, 'Rahul Shetty',   '1987-04-30', 'Male',   'B-',  '9845200205', 'Indavara, Chikkamagaluru',      'Neha Shetty - 9845200995');

-- 5. APPOINTMENTS (Past Completed, Today's Queue, Upcoming Confirmed/Pending, and Cancelled)
INSERT INTO appointments (appointment_id, booking_code, patient_id, doctor_id, appointment_date, appointment_time, status, reason, notes) VALUES
(1, 'APT-2026-0001', 1, 2, DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00', 'COMPLETED', 'Seasonal Fever & Cough',     'Vitals stable'),
(2, 'APT-2026-0002', 2, 1, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '11:00:00', 'COMPLETED', 'Routine Cardiac Checkup',    'ECG normal'),
(3, 'APT-2026-0003', 3, 4, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '14:30:00', 'COMPLETED', 'Knee Joint Pain',            'Recommended physiotherapy'),
(4, 'APT-2026-0004', 1, 1, CURDATE(),                           '15:00:00', 'CONFIRMED', 'Blood Pressure Follow-up',   'Morning fasting reading brought'),
(5, 'APT-2026-0005', 4, 3, CURDATE(),                           '15:30:00', 'CONFIRMED', 'Skin Allergy Rash',          'First consultation'),
(6, 'APT-2026-0006', 5, 2, CURDATE(),                           '16:00:00', 'PENDING',   'Annual Health Screening',    'Needs lab panel review'),
(7, 'APT-2026-0007', 2, 5, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '10:30:00', 'CONFIRMED', 'Pediatric Immunization Consult','Follow-up card attached'),
(8, 'APT-2026-0008', 3, 2, DATE_ADD(CURDATE(), INTERVAL 3 DAY), '11:30:00', 'CANCELLED', 'General Weakness',           'Cancelled by patient due to travel');

-- 6. MEDICAL RECORDS (For Completed Appointments)
INSERT INTO medical_records (record_id, appointment_id, patient_id, doctor_id, diagnosis, symptoms, prescription, follow_up_date) VALUES
(1, 1, 1, 2, 'Acute Viral Upper Respiratory Infection', 'Mild fever (100.4 F), dry cough, fatigue', 'Tab. Paracetamol 500mg BD x 3 days; Cetirizine 10mg HS x 5 days; Warm saline gargles', DATE_ADD(CURDATE(), INTERVAL 5 DAY)),
(2, 2, 2, 1, 'Essential Hypertension - Controlled',      'Occasional mild headache, BP 124/80 mmHg', 'Continue Amlodipine 5mg OD; Low-sodium diet & 30 min daily walk', DATE_ADD(CURDATE(), INTERVAL 30 DAY)),
(3, 3, 3, 4, 'Patellofemoral Strain (Right Knee)',       'Mild swelling after jogging, no ligament laxity', 'Topical Diclofenac gel BD; Quadriceps strengthening exercises; Knee cap support', DATE_ADD(CURDATE(), INTERVAL 14 DAY));

-- 7. BILLS (5% Healthcare Service Tax Applied)
INSERT INTO bills (bill_id, invoice_number, appointment_id, patient_id, consultation_fee, extra_charges, discount_amount, tax_amount, total_amount, bill_status, notes) VALUES
(1, 'INV-2026-0001', 1, 1, 500.00, 300.00, 0.00, 40.00,  840.00,  'PAID',    'Consultation + CBC Lab Panel'),
(2, 'INV-2026-0002', 2, 2, 750.00, 450.00, 100.00, 55.00, 1155.00, 'PAID',   'Cardiac Consultation + 12-Lead ECG'),
(3, 'INV-2026-0003', 3, 3, 700.00, 500.00, 0.00, 60.00,  1260.00, 'PARTIAL', 'Ortho Consult + Digital Knee X-Ray'),
(4, 'INV-2026-0004', 4, 1, 750.00, 0.00,   0.00, 37.50,  787.50,  'UNPAID',  'Cardiology Follow-up Visit');

-- 8. PAYMENTS
INSERT INTO payments (payment_id, bill_id, amount_paid, payment_method, transaction_ref, payment_date, remarks) VALUES
(1, 1, 840.00,  'UPI',  'TXN-DEMO1001', DATE_SUB(NOW(), INTERVAL 4 DAY), 'Settled via Google Pay UPI'),
(2, 2, 1155.00, 'CARD', 'TXN-DEMO1002', DATE_SUB(NOW(), INTERVAL 2 DAY), 'Settled via RuPay Debit Card'),
(3, 3, 600.00,  'CASH', 'TXN-DEMO1003', DATE_SUB(NOW(), INTERVAL 1 DAY), 'Advance counter payment');
