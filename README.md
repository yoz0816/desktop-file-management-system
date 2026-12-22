# 🔒 SecureFMS — Secure Multi-User File Management System

> **Enterprise Distributed Client-Server File Management Platform**  
> Powered by **Spring Boot 3**, **JavaFX 21**, **MySQL 8.0**, **WebSocket STOMP**, **WebRTC P2P**, and **Docker**.

---

## 📸 Screenshots

| Dashboard & File Explorer | In-App File Preview |
|:---:|:---:|
| ![Dashboard](screenshots/dashboard.png) | ![Preview](screenshots/preview.png) |

| User Authentication | Live P2P Studio / WebRTC |
|:---:|:---:|
| ![Login](screenshots/login.png) | ![Live Chat](screenshots/live_chat.png) |

---

## 🌟 Key Features

- **Distributed Architecture**: Spring Boot 3 REST API + JavaFX 21 Desktop Client.
- **Role-Based Access Control**: `ADMINISTRATOR`, `MANAGER`, and `USER` tiers.
- **Secure File Storage**: AES-256-GCM encryption at rest, SHA-256 integrity checksums.
- **In-App File Viewer**: Preview images, text, code, spreadsheets, and video recordings without leaving the app.
- **WebRTC Live Studio**: Live peer-to-peer audio/video calling and chat with STUN NAT traversal.
- **Real-Time Sync**: STOMP over WebSocket for instant file updates and system alerts.
- **Docker Support**: 1-command startup for Database & Backend Server via Docker Compose.

---

## 🚀 Quick Start (Local Run)

### 1. Run with Docker (Recommended)
```bash
docker compose up -d
```
Then launch the desktop client:
```bash
cd FileManagementSystem
mvn javafx:run
```

### 2. Run Manually

**Terminal 1 (Server):**
```bash
cd FileManagementServer
mvn spring-boot:run
```

**Terminal 2 (Client):**
```bash
cd FileManagementSystem
mvn javafx:run
```

---

## 🔑 Default Credentials

| Username | Password | Role |
|---|---|---|
| `admin` | `Admin@123` | **ADMINISTRATOR** |
| `manager` | `Manager@123` | **MANAGER** |
| `john_doe` | `User@123` | **USER** |
