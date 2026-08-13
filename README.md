# The Golden Fork — Restaurant Management System

A complete offline Windows restaurant POS and operations suite.

- **Language:** Java 17+
- **UI:** Java Swing with FlatLaf
- **Database:** Microsoft Access (`.accdb`) through JDBC / UCanAccess
- **Build:** Maven
- **Network:** None required after install

The application is a working floor system, not a demo. Orders, kitchen tickets, payments, inventory deductions, receipts and reports all read and write the Access database.

## Default login

| Role | Username | Password | Notes |
| --- | --- | --- | --- |
| Administrator | `admin` | `Admin@123` | Must change this password on first login |
| Manager | `manager` | `Manager@123` | Operations, menu, inventory, full reports |
| Cashier | `cashier` | `Cashier@123` | POS, tables, customers, basic sales reports |

Other seeded staff logins: `liam` / `Staff@123`, `priya` / `Staff@123`.

Change the administrator password immediately. Passwords are stored as PBKDF2-HMAC-SHA256 hashes, never as plain text.

## Features

1. Role-based sign-in, show/hide password, remember username, forced first-login password change
2. Live dashboard: sales, orders, tables, low stock, best sellers, daily/weekly/monthly charts
3. Full POS: dine-in / takeaway / delivery, categories, quantities, notes, discounts, GST, cash/card/other, receipts
4. Visual table board with available / occupied / reserved / cleaning, move and merge
5. Menu management with availability (unavailable items cannot be sold)
6. Order search, filters, cancel, reprint
7. Kitchen display with Pending → Preparing → Ready
8. Inventory, stock in/out, low-stock alerts, automatic recipe deduction on payment
9. Customers and order history
10. Administrator employee and user management
11. Sales, order, product, payment and inventory reports — view, print, PDF, CSV
12. Settings, backup and restore

## Requirements (development)

- JDK 17 or later (JDK 21 is recommended; `jpackage` is used for the Windows installer)
- Maven 3.8+
- Windows 10/11 for the packaged desktop app

Java is **not** required on end-user PCs if you install the jpackage build. The runtime is bundled.

## Project layout

```
RestaurantManagementSystem/
  pom.xml
  database/                 created on first run (restaurant.accdb)
  logs/                     restaurant.log
  backups/  receipts/  exports/
  scripts/                  run and package helpers
  docs/DATABASE.md          schema and relationships
  src/main/java/com/restaurant/
    Main.java
    config/   database/   models/   dao/   services/
    security/ views/      utils/    reports/
```

## Run from source

```bat
cd RestaurantManagementSystem
set JAVA_HOME=C:\Program Files\Java\jdk-21
set PATH=%JAVA_HOME%\bin;%PATH%
"C:\Program Files\NetBeans-18\netbeans\java\maven\bin\mvn.cmd" -DskipTests package
java -jar target\restaurant-management.jar
```

Or use `scripts\run.bat`.

The Access file is created automatically at `database\restaurant.accdb` next to the working directory the first time the app starts.

## Tests

```bat
set JAVA_HOME=C:\Program Files\Java\jdk-21
"C:\Program Files\NetBeans-18\netbeans\java\maven\bin\mvn.cmd" test
```

Covered without the GUI:

- Login and password hashing
- Menu CRUD and unavailable-item rules
- Order creation, GST, discounts
- Payment (rejects short cash)
- Inventory deduction and low-stock detection
- Table status updates
- Report totals against seeded sales

GUI workflows should still be clicked through after a source change. See **Manual test script** below.

## Windows installer / desktop app

```bat
scripts\package-windows.ps1
```

This runs Maven, then `jpackage`, and writes:

- `dist\TheGoldenFork\` — portable Windows app (`TheGoldenFork.exe` plus a bundled Java runtime)
- `dist\TheGoldenFork-1.0.0.msi` — only if [WiX Toolset](https://wixtoolset.org) is on PATH

Launch `dist\TheGoldenFork\TheGoldenFork.exe` (or `Launch-TheGoldenFork.bat` in the project root). The Access database lives at `database\restaurant.accdb` next to the executable. No separate Java or Microsoft Access install is required.

This machine does not have WiX, so the shipped result is the portable app folder. Copy `dist\TheGoldenFork` to any Windows 10/11 PC and run the `.exe`.

## Typical floor workflow

1. Sign in as `cashier` or `admin`
2. Open **POS**, choose a table or takeaway
3. Add menu items, notes and a discount if needed
4. **Send to kitchen**
5. On **Kitchen**, move the ticket Pending → Preparing → Ready
6. Back on POS, take **Cash / Card / Other** payment
7. Print or save the receipt
8. Inventory quantities drop for recipe items
9. **Dashboard** and **Reports** show the sale

## Manual test script

1. Login with a wrong password — error, no crash
2. Login as `admin` — forced password change
3. Dashboard numbers match Orders for today
4. Create a dine-in order on an available table — table turns Occupied
5. Unavailable menu item cannot be added (disable one in Menu first)
6. Kitchen advances the ticket
7. Payment with cash less than total is rejected
8. Successful payment marks the order Completed, table Cleaning, receipt saved under `receipts\`
9. Inventory of a recipe ingredient decreases
10. Low-stock row appears when quantity ≤ minimum
11. Manager cannot open Employees or Settings
12. Cashier cannot open Menu or Inventory
13. Backup writes an `.accdb` copy; restore asks for confirmation

## Configuration

Administrator **Settings** stores these values in the Access `Settings` table:

- Restaurant name, address, phone
- GST / tax rate
- Currency symbol
- Receipt footer
- Default table count
- Backup folder
- Allow negative stock (off by default)

## Logs and data files

| Path | Purpose |
| --- | --- |
| `database/restaurant.accdb` | Live database |
| `logs/restaurant.log` | Technical errors |
| `backups/` | Manual backups and pre-restore copies |
| `receipts/` | Saved receipt text |
| `exports/` | PDF and CSV reports |

Technical exceptions are logged. The UI shows a short message, not a stack trace.

## License

Provided as a complete local application for the project owner.
