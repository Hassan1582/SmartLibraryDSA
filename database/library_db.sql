CREATE DATABASE IF NOT EXISTS smart_library;
USE smart_library;
CREATE TABLE IF NOT EXISTS books (
  id INT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(150) NOT NULL,
  author VARCHAR(120) NOT NULL,
  category VARCHAR(80) NOT NULL,
  total_copies INT NOT NULL DEFAULT 1,
  available_copies INT NOT NULL DEFAULT 1,
  CHECK (total_copies >= 0), CHECK (available_copies >= 0), CHECK (available_copies <= total_copies)
);
CREATE TABLE IF NOT EXISTS loans (
  id INT PRIMARY KEY AUTO_INCREMENT,
  book_id INT NOT NULL,
  borrower VARCHAR(120) NOT NULL,
  issue_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  return_date TIMESTAMP NULL,
  status ENUM('ISSUED','RETURNED') DEFAULT 'ISSUED',
  FOREIGN KEY (book_id) REFERENCES books(id)
);
CREATE TABLE IF NOT EXISTS reservations (
  id INT PRIMARY KEY AUTO_INCREMENT,
  book_id INT NOT NULL,
  borrower VARCHAR(120) NOT NULL,
  reserved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  status ENUM('WAITING','FULFILLED','CANCELLED') DEFAULT 'WAITING',
  FOREIGN KEY (book_id) REFERENCES books(id)
);
INSERT INTO books(title,author,category,total_copies,available_copies)
SELECT 'Clean Code','Robert C. Martin','Programming',4,4 WHERE NOT EXISTS (SELECT 1 FROM books);
INSERT INTO books(title,author,category,total_copies,available_copies)
SELECT 'Introduction to Algorithms','Cormen et al.','Computer Science',3,3 WHERE (SELECT COUNT(*) FROM books)=1;
INSERT INTO books(title,author,category,total_copies,available_copies)
SELECT 'The Pragmatic Programmer','Andrew Hunt','Programming',2,2 WHERE (SELECT COUNT(*) FROM books)=2;
