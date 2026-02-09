CREATE DATABASE hibernate_demo;
-- Create a specific user for the app (Security Best Practice)
CREATE USER 'hibernate'@'localhost' IDENTIFIED BY 'hibernate';
GRANT ALL PRIVILEGES ON hibernate_demo.* TO 'hibernate'@'localhost';
FLUSH PRIVILEGES;