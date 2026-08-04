package com.example.webfootware.entity;

public enum ReportType {
    CURRENT_STOCK("Current Stock", "Inventory"), INVENTORY_VALUATION("Inventory Valuation", "Inventory"),
    LOW_STOCK("Low Stock", "Inventory"), OUT_OF_STOCK("Out of Stock", "Inventory"), DAMAGED_STOCK("Damaged Stock", "Inventory"),
    STOCK_MOVEMENT("Latest Stock Movement", "Inventory"), DAILY_SALES("Daily Sales", "Sales"), WEEKLY_SALES("Weekly Sales", "Sales"),
    MONTHLY_SALES("Monthly Sales", "Sales"), YEARLY_SALES("Yearly Sales", "Sales"), SALES_BY_PRODUCT("Sales by Product", "Sales"),
    SALES_BY_CATEGORY("Sales by Category", "Sales"), SALES_BY_BRAND("Sales by Brand", "Sales"), SALES_BY_CASHIER("Sales by Cashier", "Sales"),
    SALES_RETURNS("Sales Returns", "Sales"), PURCHASES("Purchase Report", "Purchasing"), PURCHASES_BY_SUPPLIER("Purchases by Supplier", "Purchasing"),
    PURCHASE_ORDER_STATUS("Purchase Order Status", "Purchasing"), GOODS_RECEIVING("Goods Receiving", "Purchasing"),
    SUPPLIER_PERFORMANCE("Supplier Performance", "Purchasing"), REVENUE("Revenue", "Financial"), COST_OF_GOODS_SOLD("Cost of Goods Sold", "Financial"),
    GROSS_PROFIT("Gross Profit", "Financial"), PROMOTION_PERFORMANCE("Promotion Performance", "Marketing"),
    TOP_SELLING_PRODUCTS("Top-Selling Products", "Analytics"), SLOW_MOVING_PRODUCTS("Slow-Moving Products", "Analytics");
    private final String label; private final String group;
    ReportType(String label,String group){this.label=label;this.group=group;}
    public String getLabel(){return label;} public String getGroup(){return group;}
}
