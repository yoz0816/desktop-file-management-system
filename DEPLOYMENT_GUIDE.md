# 🌐 Secure Multi-User File Management System — Deployment & Multi-PC Network Guide

> **Architecture**: Distributed Client-Server System  
> **Server**: Java Spring Boot 3.3.5 (REST API + Spring Security + JWT + WebSocket STOMP + WebRTC Signaling)  
> **Client**: JavaFX 21 Desktop Application (FXML + CSS + HTTP API Client + WebSocket Client + WebRTC Live P2P)  
> **Database**: MySQL 8.0  
> **Operating System**: Windows  

---

## 🏛️ System Architecture

```
                  ┌──────────────────────────────────────────────┐
                  │                 INTERNET                     │
                  │   HTTPS / REST  │  WSS / WebSocket  │ WebRTC  │
                  └──────────────┬──┴───────────────────┬────────┘
                                 ▼                      ▼
┌──────────────────────────────────────────┐   ┌──────────────────────────────────────────┐
│      Computer A (JavaFX Desktop Client)   │   │      Computer B (JavaFX Desktop Client)   │
│ ┌──────────────────────────────────────┐ │   │ ┌──────────────────────────────────────┐ │
│ │ Login / Dashboard / Files / Folders   │ │   │ │ Login / Dashboard / Files / Folders   │ │
│ │ ApiClient (JWT Bearer HTTP)          │ │   │ │ ApiClient (JWT Bearer HTTP)          │ │
│ │ WebSocketClient (STOMP real-time)    │ │   │ │ WebSocketClient (STOMP real-time)    │ │
│ │ WebRtcSignalingService               │ │   │ │ WebRtcSignalingService               │ │
│ └──────────────────┬───────────────────┘ │   │ └──────────────────┬───────────────────┘ │
└────────────────────┼─────────────────────┘   └────────────────────┼─────────────────────┘
                     │                                              │
                     │  ◄══════════════ WebRTC P2P ═══════════════►  │
                     │    (Direct Live Chat & Session Signaling)    │
                     │                                              │
                     ▼                                              ▼
       ┌──────────────────────────────────────────────────────────────────┐
       │                 SPRING BOOT BACKEND SERVER                       │
       │                   (Host: Port 8443)                              │
       │  • Spring Security + Stateless JWT Filter                       │
       │  • REST API: Auth, Files, Folders, Tags, Sharing, Logs, Health  │
       │  • WebSocket STOMP: Real-time file sync & alerts                │
       │  • WebRTC Signaling: SDP negotiation, STUN servers & presence    │
       └─────────────────────────────────┬────────────────────────────────┘
                                         ▼
                            ┌────────────────────────┐
                            │       MySQL 8.0        │
                            │  file_management_system│
                            └────────────────────────┘
```

---

## 🚀 Quick Start (Running Locally)

### Step 1: Ensure MySQL 8.0 is running
Make sure MySQL is running with database `file_management_system` on port `3306`.

### Step 2: Start the Backend Server
Double-click `start-server.bat` in the project root, or execute:
```powershell
cd C:\Users\Javaproject\FileManagementServer
mvn spring-boot:run
```
The server will start on: **`http://localhost:8443`**

### Step 3: Start the Desktop Client
Double-click `start-client.bat` in the project root, or execute:
```powershell
cd C:\Users\Javaproject\FileManagementSystem
mvn javafx:run
```

---

## 🌍 Multi-Computer Network Deployment (Different Computers)

### Scenario 1: Computers on the Same Local Network (LAN / Wi-Fi)

1. **Find the Server PC's Local IP**:
   On the computer running `FileManagementServer`, open PowerShell and run:
   ```powershell
   ipconfig
   ```
   Look for the `IPv4 Address` (for example, `192.168.1.50`).

2. **Allow Port 8443 in Windows Firewall (on Server PC)**:
   ```powershell
   New-NetFirewallRule -DisplayName "SecureFMS Server" -Direction Inbound -LocalPort 8443 -Protocol TCP -Action Allow
   ```

3. **Run Client on Computer B**:
   Copy the `FileManagementSystem` directory to Computer B, then run:
   ```powershell
   cd FileManagementSystem
   mvn javafx:run -Dserver.url=http://192.168.1.50:8443
   ```
   *Or* edit `FileManagementSystem/src/main/resources/server.properties`:
   ```properties
   server.url=http://192.168.1.50:8443
   ```

---

### Scenario 2: Computers on Different Internet Networks (Worldwide)

To connect users over the public Internet from different cities or networks:

#### Option A: Cloud / VPS Deployment (Recommended for Production)
1. Deploy `FileManagementServer` to a cloud virtual machine (AWS EC2, DigitalOcean, Azure, or Linode) with a public IP or domain name (e.g. `https://fms.yourcompany.com:8443`).
2. Run MySQL on the server.
3. Every user on any computer anywhere in the world launches the JavaFX client pointing to the domain:
   ```powershell
   mvn javafx:run -Dserver.url=https://fms.yourcompany.com:8443
   ```

#### Option B: Secure Tunnel (Ngrok or Cloudflare Tunnel — Zero Router Config)
If hosting the server from a local development PC:
1. Start the Spring Boot server locally (`http://localhost:8443`).
2. Start an Ngrok HTTP tunnel:
   ```powershell
   ngrok http 8443
   ```
3. Ngrok provides a public HTTPS URL (e.g., `https://abc123xyz.ngrok-free.app`).
4. Users on any external computer launch the client:
   ```powershell
   mvn javafx:run -Dserver.url=https://abc123xyz.ngrok-free.app
   ```

---

## 💬 Live Communication & WebRTC P2P

### Features:
1. **Live Peer Presence**: When a user logs in, they are registered with the server's WebSocket presence tracker.
2. **Real-time Live Chat**: In the dashboard, click the green **`💬 Live P2P`** button in the top toolbar to open the Live Communication window.
3. **Peer-to-Peer Calling**: Select an online peer and click **`📞 Call Peer`** to send a WebRTC SDP offer request.
4. **NAT Traversal (STUN)**: The system automatically uses Google STUN servers (`stun:stun.l.google.com:19302`) fetched from `/api/webrtc/ice-servers` to allow direct communication between peers behind different NAT routers.

---

## 🔒 Security Configuration

### 1. JWT Authentication
- When a user logs in, the server returns an HMAC-SHA256 JWT bearer token valid for 24 hours.
- The client stores this in memory via `ApiClient` and includes `Authorization: Bearer <token>` on all requests.

### 2. Enabling HTTPS / TLS (Production)
In `FileManagementServer/src/main/resources/application.properties`:
```properties
server.port=8443
server.ssl.key-store=classpath:keystore.p12
server.ssl.key-store-password=your_password
server.ssl.key-store-type=PKCS12
server.ssl.key-alias=securefms
```
When SSL is enabled, WebSocket automatically upgrades to `wss://` on the client.

---

## 📋 Default Credentials

| Username | Password | Role | Permissions |
|---|---|---|---|
| `admin` | `Admin@123` | ADMINISTRATOR | Full access: User management, backups, diagnostics, all files |
| `manager` | `Manager@123` | MANAGER | File management, department sharing, tag manager |
| `john_doe` | `User@123` | USER | Personal files, shared files, live peer communication |
