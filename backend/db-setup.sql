CREATE DATABASE IF NOT EXISTS duckstore_refactor CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'duck'@'localhost' IDENTIFIED BY 'duck';
GRANT ALL PRIVILEGES ON duckstore_refactor.* TO 'duck'@'localhost';
FLUSH PRIVILEGES;
