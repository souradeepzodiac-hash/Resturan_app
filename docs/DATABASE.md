# Database schema

Engine: Microsoft Access 2010-format `.accdb`  
Driver: UCanAccess (`jdbc:ucanaccess://…`)  
File: `database/restaurant.accdb` (created on first launch)

All application SQL uses `PreparedStatement` parameters. User input is never concatenated into SQL.

## Tables

| Table | Purpose | Primary key |
| --- | --- | --- |
| Roles | ADMINISTRATOR, MANAGER, CASHIER | RoleID |
| Employees | Staff records | EmployeeID |
| Users | Login accounts (hashed passwords) | UserID |
| MenuCategories | Starters, mains, … | CategoryID |
| MenuItems | Sellable items | ItemID / unique ItemCode |
| DiningTables | Floor tables | TableID / unique TableNumber |
| Customers | Guests | CustomerID |
| Orders | Checks | OrderID / unique OrderNumber |
| OrderItems | Lines on a check | OrderItemID |
| Payments | Tender records | PaymentID |
| Suppliers | Inventory vendors | SupplierID |
| Inventory | Ingredients and stock | InventoryID |
| InventoryTransactions | Stock in / out / adjust | TransactionID |
| RecipeComponents | Item → ingredient usage | RecipeID |
| Reservations | Table holds | ReservationID |
| Settings | Key / value configuration | SettingKey |

## Relationships

```
Roles 1──* Users *──1 Employees
Employees 1──* Orders
Customers 1──* Orders
DiningTables 1──* Orders
Orders 1──* OrderItems *──1 MenuItems
Orders 1──* Payments
MenuCategories 1──* MenuItems
MenuItems 1──* RecipeComponents *──1 Inventory
Inventory *──1 Suppliers
Inventory 1──* InventoryTransactions
DiningTables 1──* Reservations *──0..1 Customers
```

Access does not always enforce FKs as strictly as a server RDBMS. The Java services maintain those relationships.

## Important columns

**Users**

- `PasswordHash` — `iterations:salt:hash` from PBKDF2-HMAC-SHA256
- `MustChangePassword` — true for the seeded administrator
- `IsActive` — disabled accounts cannot sign in

**Orders**

- `OrderType` — Dine-in / Takeaway / Delivery
- `OrderStatus` — Pending / Preparing / Ready / Completed / Cancelled
- `PaymentStatus` — Unpaid / Paid
- Money columns are `DOUBLE`, rounded to 2 decimals in Java (`BigDecimal`)

**DiningTables.TableStatus**

- Available, Occupied, Reserved, Cleaning
- `CurrentOrderID` points at the open check

## Sample data (first launch)

- 3 roles, 5 employees / users
- 8 categories, 26 menu items
- 15 tables
- 3 suppliers, 14 inventory items, recipe links
- 6 customers
- 3 completed historical orders and 1 open kitchen ticket (`ORD-000104` on table 2)

## Backup

Administrator → Settings → Backup database copies the `.accdb` file after closing the JDBC connection. Restore replaces the live file and reopens it. A pre-restore copy is written to `backups/`.
