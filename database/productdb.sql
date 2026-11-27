-- ============================================================
-- Product Management System - MySQL setup script
-- Run this whole file once in MySQL Workbench (or the mysql CLI).
-- ============================================================

CREATE DATABASE IF NOT EXISTS productdb;
USE productdb;

DROP TABLE IF EXISTS Products;

CREATE TABLE Products (
    ProductID   INT            NOT NULL AUTO_INCREMENT,
    ProductName VARCHAR(100)   NOT NULL,
    Category    VARCHAR(100)   NOT NULL,
    Price       DECIMAL(10,2)  NOT NULL,
    Quantity    INT            NOT NULL,
    PRIMARY KEY (ProductID)
);

-- Sample data (optional - delete these lines if you want an empty table)
INSERT INTO Products (ProductName, Category, Price, Quantity) VALUES
('Wireless Mouse',      'Electronics', 799.00,  45),
('Mechanical Keyboard', 'Electronics', 3499.50, 12),
('USB-C Charger 65W',   'Electronics', 1299.00, 3),
('Notebook A4 200pg',   'Stationery',  120.00,  150),
('Gel Pen Pack of 10',  'Stationery',  85.00,   4),
('Office Chair',        'Furniture',   6999.00, 8),
('Desk Lamp LED',       'Furniture',   899.00,  2);

SELECT * FROM Products;
