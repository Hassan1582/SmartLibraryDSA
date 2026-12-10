# Smart Library Management System (DSA Project)

**Student:** Hassan  
**Course:** Data Structures & Algorithms — Semester 3  
**Technology:** Java 17, Swing GUI, MySQL 8+, JDBC, Maven

## Features
- Dashboard showing total inventory, available copies and waiting reservations.
- Add, update and delete book records.
- Search by numeric Book ID using **Binary Search**; search by title/author using linear scan.
- Issue a book and return it using its Loan ID.
- View active loans in the GUI.
- Reserve unavailable books. Reservations are served in **FIFO Queue** order; when a copy is returned, the next waiting borrower is displayed.
- Undo the latest supported operation using a **Stack (LIFO)**.
- MySQL persists books, loans and reservations.

## DSA concepts used (for viva)
| Data structure / algorithm | Where used | Why |
|---|---|---|
| `ArrayList<Book>` | In-memory inventory | Dynamic collection of books; easy traversal and display |
| `Queue<Reservation>` (`ArrayDeque`) | Waiting reservations | FIFO: first person who reserved is first in line |
| `Deque<UndoAction>` (`ArrayDeque`) | Undo history | Stack/LIFO: most recent action is undone first |
| Binary Search | Search by numeric Book ID | Searches a sorted list in O(log n) time |
| Linear Search | Search title or author | Checks each book; O(n) time |
| Comparator sorting | Sort book IDs before binary search | Binary search requires sorted data |

**Important distinction:** MySQL stores permanent records. The ArrayList, Queue and Stack are in-memory DSA structures used by the Java application. The reservation queue is reconstructed from waiting reservation rows when the app starts, so it survives restarts through MySQL.

## Setup (IntelliJ IDEA)
1. Install **JDK 17 or newer**, MySQL Server, and IntelliJ IDEA.
2. Start MySQL Server.
3. Open MySQL Workbench (or phpMyAdmin / MySQL command line) and run `database/library_db.sql`. It creates `smart_library` and the required tables, then inserts three sample books.
4. Open this folder in IntelliJ IDEA using **File → Open** and select the folder containing `pom.xml`.
5. Allow IntelliJ to load the Maven project and download MySQL Connector/J. Internet is required for the first Maven dependency download.
6. Open `src/main/java/com/hassan/library/LibraryApp.java`.
7. At the top of the file, edit these values to match your local MySQL setup:
   - `DB_URL` (normally leave as it is)
   - `DB_USER` (often `root`)
   - `DB_PASSWORD` (enter your MySQL password; default in this project is blank)
8. Run `LibraryApp.main()` using the green Run icon.

## Build / run from terminal
From the project folder:
```bash
mvn clean package
java -jar target/smart-library-dsa-1.0.0-jar-with-dependencies.jar
```
If Maven is not installed, use IntelliJ's Maven panel → Lifecycle → `package`, or simply run `LibraryApp.main()` in IntelliJ.

## How to demonstrate it
1. Add a book and show it appearing in the table and dashboard.
2. Search using its numeric ID to demonstrate Binary Search.
3. Issue a copy, then click **Active Loans** to show the generated Loan ID.
4. Reserve a book and explain FIFO order.
5. Return a loan using its Loan ID; if a reservation exists for that book, the next borrower is notified.
6. Undo the last supported action and explain Stack/LIFO.
7. Show MySQL tables `books`, `loans`, and `reservations` to demonstrate persistent storage.

## Notes / limitations
- Undo history is session-only; closing the application clears the Java Stack. Database records remain saved.
- Undo is intentionally limited to the latest operation and can be blocked if later database history depends on it.
- When a returned book has a waiting reservation, the application notifies the next borrower; the operator completes the issue manually from the Issue Book action.
- The MySQL user must have permission to create/use the database and tables.
