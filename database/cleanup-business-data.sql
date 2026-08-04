SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
BEGIN TRANSACTION;

DELETE FROM customer_feedback;
DELETE FROM sales_returns;
DELETE FROM sales_items;
DELETE FROM sales;

DELETE FROM promotion_products;
DELETE FROM promotion_categories;
DELETE FROM promotion_brands;
DELETE FROM promotion_stocks;
DELETE FROM promotions;

DELETE FROM purchase_items;
DELETE FROM purchases;

DELETE FROM stocks;
DELETE FROM products;
DELETE FROM brands;
DELETE FROM categories;
DELETE FROM suppliers;

-- Deliberately preserve users, roles, and their existing identity values.
COMMIT TRANSACTION;
