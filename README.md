# Cash P&L Pro - Production Cash Income & Expense Management System

**Cash P&L Pro** is a full-stack financial cash management application designed for daily income, Pakistani Rupee note denomination counting (Rs. 500, Rs. 1,000, Rs. 5,000), expense tracking, profit & loss calculation, real email OTP authentication, and automated Google Drive background backups.

---

## Architecture Overview

1. **Android Application (Kotlin + Jetpack Compose + Room + WorkManager)**
   - **Local Database**: Room persistence with `UserEntity`, `TransactionEntity`, `BackupAccountEntity`, `BackupRecordEntity`.
   - **Denomination Calculations**: Real-time live quantity calculator for Rs. 500, Rs. 1,000, and Rs. 5,000 notes.
   - **Background Worker**: `HourlyBackupWorker` utilizing Android `WorkManager` for hourly automated syncs.
   - **Modern Design**: Emerald Green and Gold M3 color scheme with responsive `NavigationBar` (mobile) and `NavigationRail` (tablet/desktop).

2. **C# ASP.NET Core Web API (`/backend/CashPLPro.API`)**
   - **Database**: Entity Framework Core with SQL Server / PostgreSQL support.
   - **Authentication**: Password hashing (SHA-256), Real SMTP Email OTP generation with 10-minute expiration & 3-strike attempt lockout.
   - **Google Drive Integration**: Connects Google OAuth & manages folder `"Cash P&L Pro Backup"` for storing `cash-pl-pro-backup-YYYY-MM-DD.json`.

3. **React + Vite + TypeScript Web & Capacitor Frontend (`/web`)**
   - Packaged with Capacitor for cross-platform Android Studio build compatibility.

---

## Authorized Backup Gmail Account
- **Default Authorized Gmail**: `muhammadannus0333@gmail.com`
- **Verification Flow**: Google OAuth Authentication → 6-Digit Email OTP → Verification Completed → Connected Drive Folder `"Cash P&L Pro Backup"`.

---

## How to Run & Build

### 1. Build Android Application
```bash
# Verify Kotlin compile
compile_applet
```

### 2. Run C# ASP.NET Core Backend
```bash
cd backend/CashPLPro.API
dotnet restore
dotnet ef database update
dotnet run
```

### 3. Build Web & Capacitor App
```bash
cd web
npm install
npm run build
npx cap sync android
```
