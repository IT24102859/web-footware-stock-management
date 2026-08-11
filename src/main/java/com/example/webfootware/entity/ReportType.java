package com.example.webfootware.entity;

public enum ReportType {
    CURRENT_STOCK("Current Stock", "Inventory"), INVENTORY_VALUATION("Inventory Valuation", "Inventory"),
    LOW_STOCK("Low Stock", "Inventory"), OUT_OF_STOCK("Out of Stock", "Inventory"), DAMAGED_STOCK("Damaged Stock", "Inventory"),
    STOCK_BY_SIZE("Stock by Size", "Inventory"), STOCK_BY_COLOUR("Stock by Colour", "Inventory"),
    LOW_STOCK_VARIANTS("Low Stock Variants", "Inventory"),
    STOCK_MOVEMENT("Latest Stock Movement", "Inventory"), DAILY_SALES("Daily Sales", "Sales"), WEEKLY_SALES("Weekly Sales", "Sales"),
    MONTHLY_SALES("Monthly Sales", "Sales"), YEARLY_SALES("Yearly Sales", "Sales"), SALES_BY_PRODUCT("Sales by Product", "Sales"),
    SALES_BY_VARIANT("Sales by Variant", "Sales"), PAYMENT_METHOD_REPORT("Sales by Payment Method", "Sales"), REFUNDS("Refunds", "Sales"),
    SALES_BY_SIZE("Sales by Size", "Sales"), SALES_BY_COLOUR("Sales by Colour", "Sales"),
    SALES_BY_CATEGORY("Sales by Category", "Sales"), SALES_BY_BRAND("Sales by Brand", "Sales"), SALES_BY_CASHIER("Sales by Cashier", "Sales"),
    SALES_RETURNS("Sales Returns", "Sales"), PURCHASES("Purchase Report", "Purchasing"), PURCHASES_BY_SUPPLIER("Purchases by Supplier", "Purchasing"),
    PURCHASES_BY_PRODUCT("Purchases by Product", "Purchasing"), PURCHASES_BY_VARIANT("Purchases by Variant", "Purchasing"),
    OUTSTANDING_PURCHASE_ORDERS("Outstanding Purchase Orders", "Purchasing"), RECEIVING_REPORT("Goods Receiving Detail", "Purchasing"),
    DAMAGED_GOODS("Damaged Goods Received", "Purchasing"), SUPPLIER_INVOICES("Supplier Invoices", "Purchasing"),
    SUPPLIER_PAYMENTS("Supplier Payments", "Purchasing"), SUPPLIER_OUTSTANDING("Supplier Outstanding", "Financial"),
    PURCHASE_ORDER_STATUS("Purchase Order Status", "Purchasing"), GOODS_RECEIVING("Goods Receiving", "Purchasing"),
    SUPPLIER_PERFORMANCE("Supplier Performance", "Purchasing"), REVENUE("Revenue", "Financial"), COST_OF_GOODS_SOLD("Cost of Goods Sold", "Financial"),
    GROSS_PROFIT("Gross Profit", "Financial"), PROMOTION_PERFORMANCE("Promotion Performance", "Marketing"),
    TOP_SELLING_PRODUCTS("Top-Selling Products", "Analytics"), TOP_SELLING_SIZES("Top-Selling Sizes", "Analytics"),
    SLOW_MOVING_PRODUCTS("Slow-Moving Products", "Analytics"), SLOW_MOVING_VARIANTS("Slow-Moving Variants", "Analytics"),
    TOP_CUSTOMERS("Top Customers by Revenue", "Customers"), CUSTOMERS_BY_PURCHASES("Customers by Purchases", "Customers"),
    NEW_CUSTOMERS("New Customers", "Customers"), RETURNING_CUSTOMERS("Returning Customers", "Customers"),
    LOYALTY_OUTSTANDING("Loyalty Points Outstanding", "Customers"), LOYALTY_REDEEMED("Loyalty Points Redeemed", "Customers"),
    CUSTOMER_FREQUENCY("Customer Purchase Frequency", "Customers"), AVERAGE_CUSTOMER_SPEND("Average Customer Spend", "Customers"),
    CUSTOMER_RETURNS("Customer Returns", "Customers");
    private final String label; private final String group;
    ReportType(String label,String group){this.label=label;this.group=group;}
    public String getLabel(){return label;} public String getGroup(){return group;}
}
