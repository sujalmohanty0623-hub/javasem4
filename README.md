# MediFlow OPD Management System 🏥

MediFlow is a comprehensive Outpatient Department (OPD) automation and management system designed to streamline patient registration, appointments, queue tracking, clinical consultations, electronic prescriptions, and billing.

## 🚀 Key Features
- **Role-Based Access Control:** Secure portals for **Administrators**, **Doctors**, **Receptionists**, and **Patients**.
- **Notice Board & Live Updates:** Interactive news marquee on the landing screen powered by the database.
- **Smart Queue Management:** Automated token generation and priority queues (e.g., for senior citizens).
- **Patient Portal:** Complete self-registration and personal health records.
- **Clinical Dashboard:** Doctors can view patient queues, manage consultations, record diagnoses, and issue electronic prescriptions.
- **Integrated Billing:** Receptionists can manage payments and track outstanding balances.

---

## 🔑 Login Credentials

| Role | Username (Login ID) | Password | Description |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin` | `admin123` | System settings & staff management |
| **Receptionist** | `recep1` | `recep123` | Front-desk OPD queue & billing management |
| **Doctor** | `doctor1` | `doc123` | Dr. Sarah Connor (General Physician, OPD-1) |
| **Doctor** | `nikhita` | `doc123` | Dr. Nikhita Sahu (Pediatrician, OPD-2) |
| **Doctor** | `messi` | `doc123` | Dr. Leo Messi (Sports Medicine, OPD-3) |
| **Doctor** | `harikesh` | `doc123` | Dr. Harikesh Mishra (Cardiologist, OPD-4) |

*Note: **Patients** can register directly from the application's Landing Page.*

---

## 🛠️ Installation & Setup

### Prerequisites
1. **Java Development Kit (JDK 8 or higher)** installed and added to your system environment `PATH`.
2. **MySQL Server** running locally.

### Database Configuration
1. Run the database seed script to set up the tables and default users:
   ```sql
   source db_setup.sql
   ```
2. If necessary, update the MySQL password in [DBConnection.java](src/mediflow/db/DBConnection.java):
   ```java
   private static final String PASS = "your_mysql_password";
   ```

---

## 💻 Compilation & Execution

Open your terminal or command prompt in the root of the project directory and run the following commands:

### 1. Compile the Project
```bash
javac -d bin -cp "mysql-connector-j-8.4.0.jar;src" src/mediflow/MediFlowApp.java src/mediflow/db/DBConnection.java src/mediflow/service/QueueService.java src/mediflow/ui/*.java src/mediflow/util/Session.java
```

### 2. Run the Application
```bash
java -cp "mysql-connector-j-8.4.0.jar;bin" mediflow.MediFlowApp
```
