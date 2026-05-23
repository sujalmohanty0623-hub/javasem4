CREATE DATABASE IF NOT EXISTS mediflow_db;
USE mediflow_db;

-- 1. Users Table (Role-based access)
CREATE TABLE IF NOT EXISTS users (
  user_id INT AUTO_INCREMENT PRIMARY KEY,
  login_id VARCHAR(30) UNIQUE NOT NULL,
  password VARCHAR(100) NOT NULL,
  role ENUM('ADMIN','DOCTOR','PATIENT','RECEPTIONIST') NOT NULL
);

-- 2. Patients Table
CREATE TABLE IF NOT EXISTS patients (
  patient_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT,
  hospital_number VARCHAR(20) UNIQUE,
  full_name VARCHAR(100),
  dob VARCHAR(15),
  gender VARCHAR(10),
  phone VARCHAR(15),
  email VARCHAR(100),
  address TEXT,
  blood_group VARCHAR(5),
  is_senior BOOLEAN DEFAULT FALSE,
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3. Doctors Table
CREATE TABLE IF NOT EXISTS doctors (
  doctor_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT,
  full_name VARCHAR(100),
  specialization VARCHAR(100),
  department VARCHAR(100),
  is_available BOOLEAN DEFAULT TRUE,
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 4. Appointments Table
CREATE TABLE IF NOT EXISTS appointments (
  appt_id INT AUTO_INCREMENT PRIMARY KEY,
  patient_id INT,
  doctor_id INT,
  department VARCHAR(100),
  appt_date VARCHAR(15),
  reason TEXT,
  status VARCHAR(30) DEFAULT 'SCHEDULED',
  priority VARCHAR(15) DEFAULT 'NORMAL',
  FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
  FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
);

-- 5. Tokens Table (Queue Management)
CREATE TABLE IF NOT EXISTS tokens (
  token_id INT AUTO_INCREMENT PRIMARY KEY,
  appt_id INT,
  patient_id INT,
  doctor_id INT,
  token_number INT,
  token_date VARCHAR(15),
  priority VARCHAR(15) DEFAULT 'NORMAL',
  status VARCHAR(20) DEFAULT 'WAITING', -- WAITING, IN_PROGRESS, DONE, SKIPPED
  FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
  FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
);

-- 6. Consultations Table
CREATE TABLE IF NOT EXISTS consultations (
  consult_id INT AUTO_INCREMENT PRIMARY KEY,
  patient_id INT,
  doctor_id INT,
  appt_id INT,
  consult_date VARCHAR(15),
  symptoms TEXT,
  diagnosis TEXT,
  notes TEXT,
  follow_up VARCHAR(15),
  FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
  FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
);

-- 7. Prescriptions Table
CREATE TABLE IF NOT EXISTS prescriptions (
  prescription_id INT AUTO_INCREMENT PRIMARY KEY,
  consult_id INT,
  patient_id INT,
  medicine_name VARCHAR(200),
  dosage VARCHAR(100),
  frequency VARCHAR(100),
  duration VARCHAR(100),
  instructions TEXT,
  FOREIGN KEY (consult_id) REFERENCES consultations(consult_id),
  FOREIGN KEY (patient_id) REFERENCES patients(patient_id)
);

-- 8. Billing Table
CREATE TABLE IF NOT EXISTS billing (
  bill_id INT AUTO_INCREMENT PRIMARY KEY,
  patient_id INT,
  appt_id INT,
  total_amount DOUBLE DEFAULT 0,
  amount_paid DOUBLE DEFAULT 0,
  balance_due DOUBLE DEFAULT 0,
  payment_status VARCHAR(15) DEFAULT 'PENDING',
  FOREIGN KEY (patient_id) REFERENCES patients(patient_id)
);

-- 9. Online Queries (Tele-consultation feature)
CREATE TABLE IF NOT EXISTS online_queries (
  query_id INT AUTO_INCREMENT PRIMARY KEY,
  patient_id INT,
  doctor_id INT,
  subject VARCHAR(200),
  message TEXT,
  reply TEXT,
  status VARCHAR(15) DEFAULT 'OPEN',
  FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
  FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
);

-- 10. Notices Table
CREATE TABLE IF NOT EXISTS notices (
  notice_id INT AUTO_INCREMENT PRIMARY KEY,
  content TEXT,
  priority VARCHAR(15) DEFAULT 'INFO',
  is_active BOOLEAN DEFAULT TRUE
);

-- SEED DATA
-- Default Admin (Login: admin / admin123)
INSERT IGNORE INTO users (user_id, login_id, password, role) VALUES (1, 'admin', 'admin123', 'ADMIN');

-- Default Doctor (Login: doctor1 / doc123)
INSERT IGNORE INTO users (user_id, login_id, password, role) VALUES (2, 'doctor1', 'doc123', 'DOCTOR');
INSERT IGNORE INTO doctors (doctor_id, user_id, full_name, specialization, department, is_available) VALUES (1, 2, 'Dr. Sarah Connor', 'General Physician', 'OPD-1', TRUE);

-- More Doctors
INSERT IGNORE INTO users (user_id, login_id, password, role) VALUES (4, 'nikhita', 'doc123', 'DOCTOR');
INSERT IGNORE INTO doctors (doctor_id, user_id, full_name, specialization, department, is_available) VALUES (2, 4, 'Dr. Nikhita Sahu', 'Pediatrician', 'OPD-2', TRUE);

INSERT IGNORE INTO users (user_id, login_id, password, role) VALUES (5, 'messi', 'doc123', 'DOCTOR');
INSERT IGNORE INTO doctors (doctor_id, user_id, full_name, specialization, department, is_available) VALUES (3, 5, 'Dr. Leo Messi', 'Sports Medicine', 'OPD-3', TRUE);

INSERT IGNORE INTO users (user_id, login_id, password, role) VALUES (6, 'harikesh', 'doc123', 'DOCTOR');
INSERT IGNORE INTO doctors (doctor_id, user_id, full_name, specialization, department, is_available) VALUES (4, 6, 'Dr. Harikesh Mishra', 'Cardiologist', 'OPD-4', TRUE);

-- Default Receptionist (Login: recep1 / recep123)
INSERT IGNORE INTO users (user_id, login_id, password, role) VALUES (3, 'recep1', 'recep123', 'RECEPTIONIST');


-- Notices
INSERT IGNORE INTO notices (notice_id, content, priority, is_active) VALUES (1, 'Welcome to MediFlow OPD. Our hours are 08:00 AM to 08:00 PM.', 'INFO', TRUE);
INSERT IGNORE INTO notices (notice_id, content, priority, is_active) VALUES (2, 'Free Vaccination Camp this Sunday in the Main Hall.', 'URGENT', TRUE);
