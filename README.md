# edtech — Online Learning & Digital Content Platform

A full-stack educational platform where students can explore learning materials, purchase educational content, manage their library, and securely access chapter PDFs. Administrators can manage the academic catalogue, content access, products, and orders.

## Features

### Student
- Registration and login with JWT authentication
- Browse educational content by board, class, subject, and chapter
- Search catalogue and view product details
- Shopping cart with coupon support and GST calculation
- Razorpay Test Mode payment checkout
- Library for purchased content and subscription passes
- Content access and entitlement validation
- Chapter PDF reader with server-side access control

### Admin
- Manage boards, classes, subjects, and chapters
- Upload and replace chapter PDF content
- Configure free and locked chapter access
- Manage products and pricing
- View and filter orders and payment status

## Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Angular 21, TypeScript, Angular Material, SCSS |
| Backend | Java 21, Spring Boot, Spring Security |
| Authentication | JWT |
| Database | MySQL 8 |
| Database migrations | Flyway |
| Payments | Razorpay Test Mode |
| Build tools | Maven Wrapper, pnpm |

## Architecture

The frontend communicates with the Spring Boot REST API. The backend handles authentication, catalogue and product management, checkout calculations, payment verification, entitlement issuance, and protected chapter content delivery.

```text
Angular Web Application
        |
        v
Spring Boot REST API
        |
        +---- Authentication / JWT
        +---- Catalogue & Products
        +---- Cart & Checkout
        +---- Payment Lifecycle
        +---- Library & Entitlements
        +---- Protected Chapter Reader
        |
        v
      MySQL 8
        |
        +---- Users
        +---- Catalogue
        +---- Products
        +---- Orders / Payments
        +---- Entitlements
```

## Project Structure

```text
edtech-store/
├── backend/
│   └── edtech-api/
├── frontend/
│   └── edustore-web/
├── database/
├── docs/
├── storage/
├── .env.example
└── README.md
```

## Prerequisites

- Java 21
- MySQL 8
- Node.js and pnpm
- Razorpay Test Mode credentials (for payment testing)

## Setup

### 1. Clone the repository

```bash
git clone <your-repository-url>
cd edtech-store
```

### 2. Configure environment variables

Use `.env.example` as a reference for required backend environment variables.

Spring Boot does not automatically load the root `.env` file. Configure variables in your local process environment before starting the backend.

Never commit real credentials, JWT signing keys, payment secrets, or demo passwords.

### 3. Start the backend

Detailed backend setup, database configuration, demo seeding, API examples, and payment configuration are documented here:

[Backend Setup & API Documentation](backend/edtech-api/README.md)

### 4. Start the frontend

```bash
cd frontend/edustore-web
pnpm install
pnpm start
```

The Angular development server normally runs at:

`http://localhost:4200`

The backend API runs at:

`http://localhost:8080`

## Demo Data

An optional `demo-seed` Spring profile creates demonstration catalogue entries, products, an administrator, and student accounts.

The seed is opt-in and uses environment-provided credentials. Refer to the [backend README](backend/edtech-api/README.md) for instructions.

## Payments

Razorpay integration is configured for Test Mode.

- Checkout amount is determined by the backend.
- Payment verification is performed server-side.
- Payment signature validation is implemented.
- Access entitlements are issued through the payment lifecycle.
- Payment secrets must remain backend-only.

Do not use real payments for the assignment demonstration.

## Security

- JWT-based authentication
- Role-based access for student and admin functionality
- Server-authoritative checkout amounts
- Payment signature verification
- Entitlement checks for locked content
- Protected chapter content delivery
- Secrets managed through environment variables

## Testing

### Backend

From `backend/edtech-api`:

```powershell
.\mvnw.cmd test
```

### Frontend

From `frontend/edustore-web`:

```powershell
pnpm test
```

Production build:

```powershell
pnpm build
```

## Demo Walkthrough

Suggested evaluation flow:

1. Log in as a student.
2. Browse the catalogue and open a product.
3. Add content to cart and proceed to checkout.
4. Complete a Razorpay Test Mode payment.
5. Verify purchased content appears in the library.
6. Open an entitled chapter and demonstrate locked-content access control.
7. Log in as admin and demonstrate catalogue, content, product, and order management.

## Notes

- This project is intended for assignment evaluation and local demonstration.
- Razorpay Test Mode should be used for payment demonstrations.
- Demo credentials should be supplied privately and never committed to source control.
- See the backend README for detailed setup and current implementation notes.
