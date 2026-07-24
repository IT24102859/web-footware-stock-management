# Footware Stock Management System

A comprehensive web-based footwear stock management system with role-based access control.

## Features

### Role-Based Access Control
- **IT Technician**: Manages users and roles
- **Warehouse Supervisor**: Manages stock inventory and low stock alerts
- **Sales Assistant**: Processes sales transactions and generates invoices
- **Marketing Executive**: Manages promotions and customer feedback
- **Shop Manager**: Manages suppliers and purchases
- **Accountant**: Generates financial reports

### Key Functionality
- User and role management
- Stock management with auto-generated item IDs
- Sales processing with invoice generation
- Promotion management with date validation
- Supplier management
- Financial reporting
- Customer feedback system
- Low stock alerts

## Setup Instructions

### Prerequisites
- Java 17 or higher
- Maven 3.6 or higher
- SQL Server (Server name: SANTHOSH, Database: stockmsfinal)

### Database Configuration
1. Create a SQL Server database named `stockmsfinal`
2. Update the database connection details in `src/main/resources/application.properties`:
   ```properties
   spring.datasource.url=jdbc:sqlserver://SANTHOSH:1433;databaseName=stockmsfinal;encrypt=false;trustServerCertificate=true
   spring.datasource.username=your_username
   spring.datasource.password=your_password
   ```

### Running the Application
1. Navigate to the project directory:
   ```bash
   cd web-footware-stock
   ```

2. Build the project:
   ```bash
   mvn clean install
   ```

3. Run the application:
   ```bash
   mvn spring-boot:run
   ```

4. Access the application at: `http://localhost:8080`

### Default Login Credentials
- **IT Technician**: admin / admin123
- **Warehouse Supervisor**: warehouse1 / password123
- **Sales Assistant**: sales1 / password123
- **Marketing Executive**: marketing1 / password123
- **Shop Manager**: manager1 / password123
- **Accountant**: accountant1 / password123

## Technology Stack
- Spring Boot 3.5.7
- Spring Security
- Spring Data JPA
- Thymeleaf
- Bootstrap 5
- SQL Server
- Maven

## Project Structure
```
src/
├── main/
│   ├── java/com/example/webfootware/
│   │   ├── controller/     # REST controllers for each role
│   │   ├── entity/         # JPA entities
│   │   ├── repository/     # Data repositories
│   │   ├── security/       # Security configuration
│   │   └── service/        # Business logic services
│   └── resources/
│       ├── templates/      # Thymeleaf templates
│       └── application.properties
```

## Features by Role

### IT Technician
- Add, update, delete users
- Manage roles and permissions
- User account management

### Warehouse Supervisor
- Add new stock items with auto-generated IDs
- Update and delete stock items
- View low stock alerts
- Manage inventory levels

### Sales Assistant
- Search products by name or ID
- Process sales transactions
- Apply promotions during sales
- Generate and print invoices

### Marketing Executive
- Create and manage promotions
- Set promotion dates and discounts
- View customer feedback
- Respond to customer inquiries

### Shop Manager
- Manage suppliers
- View low stock alerts
- Process purchases
- Track supplier information

### Accountant
- Generate revenue reports
- View stock value reports
- Analyze financial data
- Export reports

## Security Features
- Role-based access control
- Secure authentication
- Session management
- Password encryption

## UI Features
- Responsive design
- Modern Bootstrap UI
- Role-specific dashboards
- Real-time notifications
- Print-friendly invoices





