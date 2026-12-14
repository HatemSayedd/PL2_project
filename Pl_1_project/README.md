# Gym Membership Management System

A Java 17+ desktop application with a Swing GUI, implementing the modules in the team engineering plan:

- User sign-in, profile/password management, and ADMIN/STAFF/MEMBER role-based menus.
- Member and trainer add/update/delete/list/search, with deletion safeguards for active memberships and upcoming sessions.
- Membership plan management and payment recording.
- Subscription registration, renewal, cancellation, and automatic expiry updates.
- Training session booking, rescheduling, cancellation, and trainer overlap checks.
- Membership, date-filtered payment, and trainer session-count reports.
- First-run sample data and a default administrator account.

## Run on Windows

Install a JDK (Java 17 or newer), then run from this directory to open the desktop interface:

```powershell
.\run.bat
```

The script compiles the source into `build\classes` and opens the Swing desktop UI. Application data is stored in `data\` by default. To choose another data directory:

```powershell
.\run.bat --data=C:\gym-data
```

The original text console is still available:

```powershell
.\run.bat --console
```

The first launch creates these sample accounts:

| Role | User ID | Password |
|---|---|---|
| ADMIN | `admin` | `admin123` |
| STAFF | `staff` | `staff1234` |
| MEMBER | `member` | `member123` |

Change the default administrator password after signing in. Passwords are stored as salted PBKDF2 hashes. The local `.dat` files contain Java-serialized records and should be treated as application data.

## Data files

The `--data` directory contains `users.dat`, `members.dat`, `trainers.dat`, `plans.dat`, `subscriptions.dat`, `payments.dat`, and `sessions.dat`. Each repository writes updates through a temporary file and atomic replacement where supported.
