# DavisBase Quick Reference Guide

## Quick Start

### Compile and Run
```bash
# Compile
javac -d bin src/database/*.java

# Run
java -cp bin database.DavisBase
```

## Command Syntax Reference

### Database Operations
| Command | Syntax | Example |
|---------|--------|---------|
| Create Database | `CREATE DATABASE db_name;` | `CREATE DATABASE mydb;` |
| Use Database | `USE db_name;` | `USE mydb;` |
| Show Databases | `SHOW DATABASES;` | `SHOW DATABASES;` |
| Drop Database | `DROP DATABASE db_name;` | `DROP DATABASE mydb;` |

### Table Operations
| Command | Syntax | Example |
|---------|--------|---------|
| Create Table | `CREATE TABLE table_name (col1 type, col2 type);` | `CREATE TABLE users (id INT NOT NULL, name TEXT);` |
| Show Tables | `SHOW TABLES;` | `SHOW TABLES;` |
| Drop Table | `DROP TABLE table_name;` | `DROP TABLE users;` |

### Data Operations
| Command | Syntax | Example |
|---------|--------|---------|
| Insert | `INSERT INTO table_name VALUES (val1, val2);` | `INSERT INTO users VALUES (1, John);` |
| Select All | `SELECT * FROM table_name;` | `SELECT * FROM users;` |
| Select Columns | `SELECT col1, col2 FROM table_name;` | `SELECT id, name FROM users;` |
| Select with WHERE | `SELECT * FROM table_name WHERE col = val;` | `SELECT * FROM users WHERE id = 1;` |
| Update | `UPDATE table_name SET col = val WHERE condition;` | `UPDATE users SET name = Jane WHERE id = 1;` |
| Delete | `DELETE FROM table_name WHERE condition;` | `DELETE FROM users WHERE id = 1;` |

## Data Types

| Type | Size | Range/Description |
|------|------|-------------------|
| TINYINT | 1 byte | -128 to 127 |
| SMALLINT | 2 bytes | -32,768 to 32,767 |
| INT | 4 bytes | -2,147,483,648 to 2,147,483,647 |
| BIGINT | 8 bytes | -9,223,372,036,854,775,808 to 9,223,372,036,854,775,807 |
| REAL | 4 bytes | Single-precision floating point |
| DOUBLE | 8 bytes | Double-precision floating point |
| DATE | 8 bytes | Format: `yyyy-MM-dd` |
| DATETIME | 8 bytes | Format: `yyyy-MM-dd_HH:mm:ss` |
| TEXT | Variable | Variable-length string |

## WHERE Clause Operators

| Operator | Description | Example |
|----------|-------------|---------|
| `=` | Equal to | `WHERE id = 5` |
| `>` | Greater than | `WHERE age > 18` |
| `<` | Less than | `WHERE salary < 50000` |
| `>=` | Greater than or equal | `WHERE score >= 90` |
| `<=` | Less than or equal | `WHERE price <= 100` |
| `<>` | Not equal to | `WHERE status <> active` |

## System Tables

### davisbase_tables
Contains information about all tables in the database.
```sql
SELECT * FROM davisbase_tables;
```
Columns:
- `rowid` (INT): Unique table identifier
- `table_name` (TEXT): Name of the table

### davisbase_columns
Contains information about all columns in all tables.
```sql
SELECT * FROM davisbase_columns;
```
Columns:
- `rowid` (INT): Unique column identifier
- `table_name` (TEXT): Name of the table
- `column_name` (TEXT): Name of the column
- `data_type` (TEXT): Data type of the column
- `ordinal_position` (TINYINT): Position of column in table
- `is_nullable` (TEXT): "YES" or "NO"

## Common Patterns

### Pattern 1: Create a Simple Table
```sql
CREATE TABLE products (
    id INT NOT NULL,
    name TEXT NOT NULL,
    price DOUBLE,
    stock INT
);
```

### Pattern 2: Insert Multiple Records
```sql
INSERT INTO products VALUES (1, Laptop, 999.99, 50);
INSERT INTO products VALUES (2, Mouse, 29.99, 200);
INSERT INTO products VALUES (3, Keyboard, 79.99, 150);
```

### Pattern 3: Query with Filter
```sql
SELECT name, price FROM products WHERE price < 100;
```

### Pattern 4: Update Record
```sql
UPDATE products SET stock = 45 WHERE id = 1;
```

### Pattern 5: Delete Record
```sql
DELETE FROM products WHERE id = 2;
```

### Pattern 6: View Table Structure
```sql
SELECT column_name, data_type, is_nullable 
FROM davisbase_columns 
WHERE table_name = products;
```

## Important Notes

1. **Semicolon Required**: All commands must end with a semicolon (`;`)
2. **Case Insensitive**: Commands are case-insensitive
3. **No Quotes**: String values in INSERT/UPDATE don't use quotes
4. **NOT NULL**: Specify NOT NULL during table creation to make columns mandatory
5. **First Column**: The first column always acts as the primary key (rowid)
6. **Date Format**: Use underscore in DATETIME: `2024-01-15_14:30:00`
7. **Default Database**: `user_data` is the default database
8. **System Catalog**: Located in `data/catalog/` directory

## Exit Commands

| Command | Description |
|---------|-------------|
| `EXIT;` | Exit DavisBase |
| `HELP;` | Show help information |
| `VERSION;` | Show version information |

## Error Messages

| Error | Cause | Solution |
|-------|-------|----------|
| "Table ... already exists" | Creating duplicate table | Use different name or drop existing table |
| "Table ... does not exist" | Operating on non-existent table | Check table name with SHOW TABLES |
| "NULL value constraint violation" | Inserting NULL into NOT NULL column | Provide a value for the column |
| "Uniqueness constraint violation" | Duplicate rowid | Use unique value for first column |
| "Database doesn't exist" | Switching to non-existent database | Check database name with SHOW DATABASES |

## Tips & Tricks

1. **Check Before Drop**: Always use `SHOW TABLES` before dropping
2. **View Metadata**: Query system tables to understand structure
3. **Test Queries**: Start with SELECT before UPDATE/DELETE
4. **Backup**: Copy `data/` directory for backup
5. **Clean Install**: Delete `data/` directory to reset database

## File Locations

```
data/
├── catalog/                    # System catalog
│   ├── davisbase_tables.tbl   
│   └── davisbase_columns.tbl  
└── [database_name]/            # Your databases
    └── [table_name]/           
        ├── [table_name].tbl    # Table data
        └── *.ndx               # Index files
```

## Performance Considerations

- **Indexing**: Automatic index creation for all columns
- **Page Size**: 512 bytes per page
- **B-tree Structure**: Efficient for key-based lookups
- **Sequential Scans**: Used for queries without key-based WHERE clause

## Troubleshooting

### Issue: Application won't start
**Solution**: Ensure you're running from the correct directory with proper classpath

### Issue: Data not persisting
**Solution**: Check file permissions on `data/` directory

### Issue: Table appears empty after insert
**Solution**: Verify successful insert with SELECT query

### Issue: Slow queries
**Solution**: B-tree indexing helps with key-based lookups; full scans are slower

---

For detailed documentation, see the main [README.md](../README.md) file.
