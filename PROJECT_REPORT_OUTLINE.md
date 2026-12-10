# Smart Library Management System — Project Report

## 1. Introduction
The Smart Library Management System is a desktop application developed to manage books, borrowers, book issuing/returning and reservations. It combines Java Swing for the graphical user interface, MySQL for permanent data storage and data structures for efficient operations.

## 2. Objectives
- Maintain book inventory and availability.
- Search books by ID, title or author.
- Record issue and return transactions.
- Manage waiting borrowers fairly using FIFO reservation order.
- Demonstrate ArrayList, Queue, Stack, searching and sorting.

## 3. Tools and Technologies
Java 17, Swing, JDBC, MySQL 8+, IntelliJ IDEA and Maven.

## 4. Data Structures and Algorithms
- ArrayList stores the current in-memory inventory.
- Queue (ArrayDeque) stores waiting reservations in FIFO order.
- Stack (ArrayDeque used through Deque) stores undo actions in LIFO order.
- Binary Search searches a sorted ArrayList by Book ID, O(log n).
- Linear Search scans titles/authors, O(n).

## 5. Database Design
- `books`: book details, total copies and available copies.
- `loans`: borrower, book, issue date, return date and status.
- `reservations`: borrower, book, reservation time and status.
Relationships: one book can have many loan records and many reservation records. `book_id` is a foreign key in both transaction tables.

## 6. Main Modules
Dashboard, Book Management, Search, Issue Book, Active Loans, Return Book, Reservation Queue and Undo.

## 7. Conclusion
The project demonstrates how core DSA concepts can be applied to a practical library workflow while MySQL maintains persistent records. The GUI makes the operations accessible to a user without requiring SQL commands for routine tasks.
