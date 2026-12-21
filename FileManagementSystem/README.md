# 🔒 SecureFMS — Secure Multi-User Desktop File Management System

> Enterprise JavaFX 21 desktop application with MySQL 8.0, role-based access control, AES-256-GCM file encryption, and a full audit log.

---

## 📋 Features

| Feature | Details |
|---|---|
| **Authentication** | BCrypt hashed passwords, Register / Sign In / Sign Out |
| **Role-Based Access** | ADMINISTRATOR · MANAGER · USER with UI-level enforcement |
| **File Management** | Upload, Download, Rename, Delete (Trash → Restore), Zip export |
| **Folder Navigation** | Nested folders with breadcrumb path display |
| **File Categories** | Auto-sorted: Documents, Images, Videos, PDF, Spreadsheets, Other |
| **File Preview** | Images inline, text files in editor, metadata for others |
| **Version Control** | Full revision history, revert to past versions, upload new revisions |
| **File Sharing** | Share files with granular permissions (View / Download / Edit / Delete / Share) |
| **AES-256-GCM Encryption** | Encrypt & Decrypt files at rest with passphrase-derived keys (PBKDF2 + GCM) |
| **SHA-256 Checksums** | File integrity verification on every upload |
| **Recycle Bin** | Soft-delete → restore or permanently delete |
| **Audit Log** | Every action logged: login, upload, download, rename, delete, encrypt, etc. |
| **Notifications** | Per-user notification system with unread badge |
| **User Management** | Admin can create, suspend, and reset passwords for any user |
| **File Tagging** | Custom color-coded labels, tag manager, usage metrics, batch assign/remove |
| **Advanced Filtering** | Multi-criteria search by file extension, size range, date modified, encryption status, and tags |
| **Active Filter Chips** | Interactive removable filter tags ribbon with live filtered item ratio counter |
| **Storage Quotas** | Per-user quota tracking with visual progress bar |
| **System Health** | JVM memory, OS, disk space, DB latency, entity counts |
| **Database Backups** | Admin can create database backup records on demand |

---

## 🛠 Technology Stack

| Layer | Technology |
|---|---|
| UI | JavaFX 21 + FXML + Custom Dark CSS |
| Database | MySQL 8.0 |
| Password Security | jBCrypt |
| File Encryption | AES-256-GCM (PBKDF2WithHmacSHA256) |
| Build Tool | Apache Maven 3 |
| Java Version | Java 21 (LTS) |

---

## ⚙️ Prerequisites

- **Java 21 JDK** — [Adoptium / Oracle](https://adoptium.net/)
- **MySQL 8.0** running locally on `localhost:3306`
- **Apache Maven 3.8+** — [maven.apache.org](https://maven.apache.org/)

---

## 🗄️ Database Setup

1. Log in to MySQL:
   ```sql
   mysql -u root -p
   ```

2. Create the schema and tables:
   ```bash
   mysql -u root -p < database/schema.sql
   ```

3. Load sample data (users, roles, demo files):
   ```bash
   mysql -u root -p < database/sample_data.sql
   ```

4. Verify connection settings in [`src/main/resources/database.properties`](src/main/resources/database.properties):
   ```properties
   db.host=localhost
   db.port=3306
   db.name=file_management_db
   db.user=root
   db.password=your_password
   ```

---

## 🚀 Running the Application

### Option A — Maven JavaFX Plugin (Development)
```bash
mvn javafx:run
```

### Option B — Fat JAR (Production)
```bash
# Build first
mvn package -DskipTests

# Run
java -jar target/SecureFMS-1.0.0-all.jar
```

---

## 👤 Demo Accounts

| Role | Username | Password |
|---|---|---|
| 🛡️ Administrator | `admin` | `Admin@123` |
| 💼 Manager | `manager` | `Manager@123` |
| 👤 Regular User | `john_doe` | `User@123` |

> You can also use the **⚡ Fast Demo Login** buttons on the login screen.

---

## 🗂 Project Structure

```
FileManagementSystem/
├── database/
│   ├── schema.sql          # Full DDL — tables, indexes, triggers
│   ├── sample_data.sql     # Demo users, roles, files, folders
│   └── backup.sql          # Latest backup
├── storage/
│   ├── documents/          # Uploaded documents
│   ├── images/             # Uploaded images
│   ├── videos/             # Uploaded videos
│   ├── pdf/                # Uploaded PDFs
│   ├── spreadsheets/       # Uploaded spreadsheets
│   └── other/              # Misc file uploads
├── src/main/java/com/filemanagement/
│   ├── App.java            # JavaFX Application entry point
│   ├── Main.java           # CLI launcher (module-path bypass)
│   ├── controller/         # LoginController · DashboardController
│   ├── dao/                # 11 DAOs (File, Folder, User, Trash, etc.)
│   ├── database/           # DatabaseConnection · DatabaseInitializer
│   ├── model/              # 13 entity models
│   ├── service/            # 9 business-logic services
│   └── util/               # PasswordUtil · FileCryptoUtil · ZipUtil
├── src/main/resources/
│   ├── fxml/               # login.fxml · dashboard.fxml
│   ├── css/                # style.css (dark theme)
│   └── database.properties # DB connection config
└── pom.xml
```

---

## 🔐 Security Notes

- Passwords are hashed with **BCrypt** (cost factor 12) — never stored in plain text.
- File encryption uses **AES-256-GCM** with a random 128-bit salt and 96-bit IV per file.
- The encryption key is derived via **PBKDF2WithHmacSHA256** (65,536 iterations).
- Every sensitive action is recorded in the **audit activity log**.

---

## 📄 License

MIT License — free for educational and commercial use.
