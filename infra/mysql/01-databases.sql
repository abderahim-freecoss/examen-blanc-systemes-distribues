CREATE DATABASE IF NOT EXISTS customers;
CREATE DATABASE IF NOT EXISTS inventory;
CREATE DATABASE IF NOT EXISTS orders;
GRANT ALL PRIVILEGES ON customers.* TO 'exam_app'@'%';
GRANT ALL PRIVILEGES ON inventory.* TO 'exam_app'@'%';
GRANT ALL PRIVILEGES ON orders.* TO 'exam_app'@'%';
