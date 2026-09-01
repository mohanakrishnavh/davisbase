# DavisBase

[![Java Version](https://img.shields.io/badge/Java-8%2B-blue.svg)](https://www.oracle.com/java/)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)

DavisBase is a lightweight, custom database management system (DBMS) implemented in Java. It provides a SQL-like interface for data manipulation and storage, featuring a custom storage engine with B-tree indexing and page-based file organization.

## 📋 Table of Contents

- [Features](#features)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Testing](#testing)
- [Usage](#usage)
- [Supported Commands](#supported-commands)
- [Examples](#examples)
- [Technical Details](#technical-details)
- [Contributing](#contributing)
- [License](#license)

## ✨ Features

- **SQL-like Interface**: Familiar SQL syntax for database operations
- **Multiple Databases**: Create and manage multiple databases
- **Data Definition Language (DDL)**: CREATE, DROP operations for tables and databases
- **Data Manipulation Language (DML)**: INSERT, UPDATE, DELETE operations
- **Query Language (VDL)**: SELECT with WHERE clause support
- **B-tree Indexing**: Efficient data retrieval using B-tree index structure
- **Page-based Storage**: Efficient disk space management with 512-byte pages
- **Data Type Support**: TINYINT, SMALLINT, INT, BIGINT, REAL, DOUBLE, DATE, DATETIME, TEXT
- **System Catalog**: Metadata management for tables and columns
- **NULL Constraint Enforcement**: Support for nullable and non-nullable columns
- **Interactive Shell**: Command-line interface for database interaction

## 🏗️ Architecture

DavisBase follows a modular architecture with the following key components:

### Core Components

1. **DavisBase** (`DavisBase.java`)
   - Main application entry point
   - Command parser and interpreter
   - User interface and session management
   - Database initialization and context management

2. **Table** (`Table.java`)
   - Table creation and deletion
   - Data manipulation (INSERT, UPDATE, DELETE)
   - Query execution (SELECT)
   - Metadata management
   - Index file management

3. **Page** (`Page.java`)
   - Page-based storage management
   - B-tree operations (split, insert)
   - Cell management (interior and leaf cells)
   - Page navigation and pointer management

4. **Buffer** (`Buffer.java`)
   - Query result buffering
   - Display formatting
   - Data presentation

### Storage Architecture

```
data/
├── catalog/                    # System catalog
│   ├── davisbase_tables.tbl   # Table metadata
│   └── davisbase_columns.tbl  # Column metadata
└── [database_name]/            # User databases
    └── [table_name]/           # Table directory
        ├── [table_name].tbl    # Table data file
        ├── [column_name].ndx   # Index files (per column)
        └── ...
```

### Page Structure

- **Page Size**: 512 bytes
- **Page Types**:
  - Interior Pages (0x05): B-tree internal nodes
  - Leaf Pages (0x0D): Data storage nodes

## 📁 Project Structure

```
davisbase/
├── bin/                        # Compiled class files
│   └── database/
│       ├── Buffer.class
│       ├── DavisBase.class
│       ├── Page.class
│       └── Table.class
├── src/                        # Source code
│   └── database/
│       ├── DavisBase.java     # Main application
│       ├── Page.java          # Page management
│       └── Table.java         # Table operations
├── docs/                       # Documentation
│   └── USER_MANUAL.docx       # User manual
├── lib/                        # External libraries (if any)
├── data/                       # Database files (created at runtime)
├── .classpath                  # Eclipse classpath configuration
├── .project                    # Eclipse project configuration
├── .settings/                  # Eclipse settings
├── .gitignore                  # Git ignore rules
└── README.md                   # This file
```

## 🔧 Prerequisites

- **Java Development Kit (JDK)**: Version 8 or higher
- **Operating System**: Windows, macOS, or Linux
- **IDE** (optional): Eclipse, IntelliJ IDEA, or any Java IDE

## 📦 Installation

### Option 1: Using Command Line

1. **Clone the repository**
   ```bash
   git clone https://github.com/mohanakrishnavh/davisbase.git
   cd davisbase
   ```

2. **Compile the source code**
   ```bash
   javac -d bin src/database/*.java
   ```

3. **Run the application**
   ```bash
   java -cp bin database.DavisBase
   ```

### Option 2: Using Eclipse IDE

1. **Clone the repository**
   ```bash
   git clone https://github.com/mohanakrishnavh/davisbase.git
   ```

2. **Import the project**
   - Open Eclipse
   - File → Import → Existing Projects into Workspace
   - Select the `davisbase` directory
   - Click Finish

3. **Run the application**
   - Right-click on `DavisBase.java`
   - Select Run As → Java Application

### Option 3: Using IntelliJ IDEA

1. **Clone the repository**
   ```bash
   git clone https://github.com/mohanakrishnavh/davisbase.git
   ```

2. **Open the project**
   - Open IntelliJ IDEA
   - File → Open → Select the `davisbase` directory

3. **Run the application**
   - Right-click on `DavisBase.java`
   - Select Run 'DavisBase.main()'

## 🧪 Testing

```bash
./run_tests.sh
```

This compiles `src/` and `test/` together and runs an integration test
suite (`test/database/DatabaseEngineTest.java`) against a real, throwaway
on-disk data directory — the engine has no seam for isolating the
page/file logic from the filesystem, so these are integration tests, not
mocked unit tests. Coverage:

- Create a table, insert a row, read it back and verify the values
  round-trip correctly.
- Multiple rows all round-trip correctly.
- A `NOT NULL` column rejects an insert with `null` in it.
- Inserting a duplicate primary key is rejected and the original row is
  left unchanged.
- **Page splitting**: inserting enough rows to overflow a single 512-byte
  page and confirming every row is still present and correct afterward
  (this is the highest-risk area for a hand-rolled B-tree-style storage
  engine — silent data loss across a split is exactly the kind of bug
  that's invisible without a test like this).

There's no JUnit dependency — the project has no build tool (no
Maven/Gradle, just `javac` via `build.sh`), so `test/database/TestRunner.java`
is a small, dependency-free reflection-based harness instead of vendoring
a jar for it. It runs every `public void testXxx()` method on a test
class and reports pass/fail; see its Javadoc for details.

**A note on the schema convention**, discovered while writing these tests
and worth knowing before extending them: `Table.insertInto`'s `values`
array has exactly one entry per declared column — there's no separate
explicit rowid parameter. The *first* declared column's value is used
directly as the B-tree key (`Table.java`'s `key = Integer(values[0])`),
and that value is not additionally re-stored in the row's payload. In
effect, a table's first column always functions as its primary key.
Passing an extra, separate "key" value (i.e., a `values` array one longer
than the column count) causes an `ArrayIndexOutOfBoundsException` deep in
`Page.insertLeafCell` that looks exactly like an off-by-one bug in the
engine — it isn't one; see `DatabaseEngineTest`'s class Javadoc for the
full trace confirming this.

## 🚀 Usage

### Starting DavisBase

When you run DavisBase, you'll see the interactive shell:

```
************************************************************************************************************************
Welcome to DavisBase Version 1.0
Type "help;" to view all the commands supported by DavisBase
************************************************************************************************************************
davisql>
```

### Basic Workflow

1. **Create a database** (optional, uses `user_data` by default)
2. **Switch to a database**
3. **Create tables**
4. **Insert data**
5. **Query data**
6. **Update/Delete data as needed**
7. **Exit when done**

## 📝 Supported Commands

### Database Management

```sql
-- Create a new database
CREATE DATABASE database_name;

-- Show all databases
SHOW DATABASES;

-- Switch to a database
USE database_name;

-- Drop a database
DROP DATABASE database_name;
```

### Data Definition Language (DDL)

```sql
-- Create a table
CREATE TABLE table_name (
    column1 datatype [NOT NULL],
    column2 datatype [NOT NULL],
    ...
);

-- Show all tables in current database
SHOW TABLES;

-- Drop a table
DROP TABLE table_name;
```

### Data Manipulation Language (DML)

```sql
-- Insert data
INSERT INTO table_name VALUES (value1, value2, ...);

-- Update data
UPDATE table_name SET column_name = value WHERE condition;

-- Delete data
DELETE FROM table_name WHERE condition;
```

### Query Language (VDL)

```sql
-- Select all columns
SELECT * FROM table_name;

-- Select specific columns
SELECT column1, column2 FROM table_name;

-- Select with condition
SELECT * FROM table_name WHERE column_name = value;
SELECT * FROM table_name WHERE column_name > value;
SELECT * FROM table_name WHERE column_name < value;
SELECT * FROM table_name WHERE column_name >= value;
SELECT * FROM table_name WHERE column_name <= value;
SELECT * FROM table_name WHERE column_name <> value;
```

### System Commands

```sql
-- Display help
HELP;

-- Show version
VERSION;

-- Exit the application
EXIT;
```

### Supported Data Types

- **TINYINT**: 1-byte integer
- **SMALLINT**: 2-byte integer
- **INT**: 4-byte integer
- **BIGINT**: 8-byte integer
- **REAL**: 4-byte floating point
- **DOUBLE**: 8-byte floating point
- **DATE**: Date value (format: yyyy-MM-dd)
- **DATETIME**: Date and time value (format: yyyy-MM-dd_HH:mm:ss)
- **TEXT**: Variable-length string

## 💡 Examples

### Example 1: Employee Database

```sql
-- Create and use database
davisql> CREATE DATABASE company;
davisql> USE company;

-- Create employees table
davisql> CREATE TABLE employees (
    id INT NOT NULL,
    name TEXT NOT NULL,
    department TEXT,
    salary DOUBLE,
    hire_date DATE
);

-- Insert employees
davisql> INSERT INTO employees VALUES (1, John Doe, Engineering, 75000.00, 2020-01-15);
davisql> INSERT INTO employees VALUES (2, Jane Smith, Marketing, 65000.00, 2019-06-20);
davisql> INSERT INTO employees VALUES (3, Bob Johnson, Engineering, 80000.00, 2018-03-10);

-- Query all employees
davisql> SELECT * FROM employees;

-- Query employees in Engineering
davisql> SELECT name, salary FROM employees WHERE department = Engineering;

-- Update salary
davisql> UPDATE employees SET salary = 85000.00 WHERE id = 3;

-- Delete an employee
davisql> DELETE FROM employees WHERE id = 2;

-- Show all tables
davisql> SHOW TABLES;

-- Drop table
davisql> DROP TABLE employees;
```

### Example 2: Student Database

```sql
-- Use default database
davisql> USE user_data;

-- Create students table
davisql> CREATE TABLE students (
    student_id INT NOT NULL,
    name TEXT NOT NULL,
    age TINYINT,
    gpa REAL,
    enrollment_date DATETIME
);

-- Insert students
davisql> INSERT INTO students VALUES (101, Alice Brown, 20, 3.8, 2021-08-25_09:00:00);
davisql> INSERT INTO students VALUES (102, Charlie Davis, 22, 3.5, 2020-08-25_09:00:00);
davisql> INSERT INTO students VALUES (103, Diana Evans, 19, 3.9, 2022-08-25_09:00:00);

-- Query students with high GPA
davisql> SELECT * FROM students WHERE gpa > 3.7;

-- Query system tables
davisql> SELECT * FROM davisbase_tables;
davisql> SELECT * FROM davisbase_columns WHERE table_name = user_data.students;
```

### Example 3: Inventory Management

```sql
-- Create products table
davisql> CREATE TABLE products (
    product_id INT NOT NULL,
    product_name TEXT NOT NULL,
    quantity INT,
    price DOUBLE,
    last_updated DATETIME
);

-- Insert products
davisql> INSERT INTO products VALUES (1001, Laptop, 50, 899.99, 2024-01-10_14:30:00);
davisql> INSERT INTO products VALUES (1002, Mouse, 200, 19.99, 2024-01-10_14:30:00);
davisql> INSERT INTO products VALUES (1003, Keyboard, 150, 49.99, 2024-01-10_14:30:00);

-- Update quantity
davisql> UPDATE products SET quantity = 45 WHERE product_id = 1001;

-- Find products with low stock
davisql> SELECT product_name, quantity FROM products WHERE quantity < 100;
```

## 🔬 Technical Details

### Storage Format

- **File Extension**: `.tbl` for table data, `.ndx` for index files
- **Page Size**: 512 bytes fixed
- **Page Header**: Contains page type, cell count, content offset, rightmost pointer, parent pointer
- **Cell Array**: Array of cell offsets within the page
- **Payload**: Actual data stored in cells

### B-tree Implementation

- **Interior Nodes**: Store keys and child page pointers
- **Leaf Nodes**: Store actual data records
- **Splitting**: Automatic page splitting when full
- **Navigation**: Efficient key-based lookup

### Indexing

- **Automatic Index Creation**: Index files created for each column
- **Index Format**: Column value → row location mapping
- **Index Files**: Stored alongside table data files

### System Catalog

Two system tables maintain database metadata:

1. **davisbase_tables**: Table information
   - rowid (INT)
   - table_name (TEXT)

2. **davisbase_columns**: Column information
   - rowid (INT)
   - table_name (TEXT)
   - column_name (TEXT)
   - data_type (TEXT)
   - ordinal_position (TINYINT)
   - is_nullable (TEXT)

### Constraints

- **NOT NULL**: Enforced during INSERT and UPDATE
- **Primary Key**: First column (rowid) serves as unique identifier
- **Uniqueness**: Enforced on rowid column

## 🤝 Contributing

Contributions are welcome! Here's how you can help:

1. **Fork the repository**
2. **Create a feature branch**
   ```bash
   git checkout -b feature/your-feature-name
   ```
3. **Commit your changes**
   ```bash
   git commit -m "Add your feature description"
   ```
4. **Push to the branch**
   ```bash
   git push origin feature/your-feature-name
   ```
5. **Open a Pull Request**

### Development Guidelines

- Follow Java naming conventions
- Add comments for complex logic
- Test thoroughly before submitting
- Update documentation as needed

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 👤 Author

**Mohanakrishna VH**
- GitHub: [@mohanakrishnavh](https://github.com/mohanakrishnavh)

## 🙏 Acknowledgments

- Inspired by SQLite and other lightweight database systems
- Built as an educational project to understand database internals
- Special thanks to the database systems community

## 📞 Support

For issues, questions, or suggestions:
- Open an issue on GitHub
- Check the user manual in `docs/USER_MANUAL.docx`

## 🗺️ Roadmap

Future enhancements planned:

- [ ] Support for JOIN operations
- [ ] Transaction support (ACID properties)
- [ ] Multiple WHERE conditions with AND/OR
- [ ] ORDER BY and GROUP BY clauses
- [ ] Aggregate functions (COUNT, SUM, AVG, MIN, MAX)
- [ ] User authentication and permissions
- [ ] Backup and restore functionality
- [ ] Query optimization
- [ ] Network protocol support
- [ ] GUI client application

## 📚 Additional Resources

- **User Manual**: Detailed usage instructions in `docs/USER_MANUAL.docx`
- **Source Code Documentation**: Inline comments in source files
- **Database Theory**: Learn more about B-trees and storage engines

---

**Note**: This is an educational database system. For production use, consider established DBMS solutions like PostgreSQL, MySQL, or SQLite.
