# StyleVerse – E-Commerce Clothing Platform

A full-stack e-commerce clothing platform with Spring Boot backend and plain HTML/CSS/JS frontend.

---

## 📁 Project Structure

```
styleverse-ecommerce/
├── backend/                        ← Spring Boot (Java 17)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/ecommerce/
│       │   ├── config/             ← Security, App config
│       │   ├── controller/         ← REST API controllers
│       │   ├── dto/                ← Request/Response DTOs
│       │   ├── entity/             ← JPA Entities (DB models)
│       │   ├── enums/              ← Role, OrderStatus, PaymentStatus
│       │   ├── exception/          ← Global exception handler
│       │   ├── repository/         ← Spring Data JPA repos
│       │   ├── security/           ← JWT auth
│       │   └── service/            ← Business logic
│       └── resources/
│           └── application.properties
│
└── frontend-html/                  ← Pure HTML + CSS + JS (no framework)
    ├── index.html                  ← Homepage
    ├── login.html
    ├── register.html
    ├── css/
    │   └── style.css               ← All styles
    ├── js/
    │   ├── api.js                  ← All API calls
    │   └── app.js                  ← Shared utilities, navbar, footer
    └── pages/
        ├── products.html           ← Product listing + filters
        ├── product-detail.html     ← Product detail + reviews
        ├── cart.html               ← Shopping cart
        ├── checkout.html           ← Checkout + Razorpay
        ├── orders.html             ← My orders
        ├── order-detail.html       ← Order detail + tracking timeline
        ├── wishlist.html
        ├── profile.html            ← Profile + addresses
        ├── admin/
        │   ├── dashboard.html      ← Admin dashboard + charts
        │   ├── products.html       ← Product management
        │   ├── orders.html         ← Order management
        │   ├── categories.html     ← Category management
        │   ├── users.html          ← User + delivery team management
        │   └── reports.html        ← Excel report downloads
        └── delivery/
            └── dashboard.html      ← Delivery map (Google Maps)
```

---

## ⚙️ Tech Stack

| Layer     | Technology                          |
|-----------|--------------------------------------|
| Backend   | Spring Boot 3.2, Java 17            |
| Database  | MySQL 8                              |
| Security  | Spring Security + JWT                |
| Payment   | Razorpay                             |
| Maps      | Google Maps JavaScript API           |
| Email     | Gmail SMTP (Spring Mail)             |
| Reports   | Apache POI (Excel .xlsx)             |
| Frontend  | HTML5 + CSS3 + Vanilla JavaScript    |
| Charts    | Chart.js (CDN)                       |

---

## 🚀 Setup Instructions

### 1. Database
```sql
CREATE DATABASE ecommerce_clothing;
```

### 2. Backend Configuration
Edit `backend/src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/ecommerce_clothing
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD

spring.mail.username=your_email@gmail.com
spring.mail.password=your_gmail_app_password

razorpay.key.id=YOUR_RAZORPAY_KEY_ID
razorpay.key.secret=YOUR_RAZORPAY_KEY_SECRET

google.maps.api.key=YOUR_GOOGLE_MAPS_API_KEY
```

### 3. Run Backend
```bash
cd backend
mvn spring-boot:run
```
Backend runs at: `http://localhost:8080/api`

### 4. Frontend Configuration
In `frontend-html/js/api.js`, update BASE_URL if needed:
```js
const BASE_URL = 'http://localhost:8080/api';
```

In `frontend-html/pages/checkout.html`, replace:
```js
const RAZORPAY_KEY = 'YOUR_RAZORPAY_KEY_ID';
```

In `frontend-html/pages/delivery/dashboard.html`, replace:
```html
<script src="https://maps.googleapis.com/maps/api/js?key=YOUR_GOOGLE_MAPS_API_KEY&callback=initMap" ...>
```

### 5. Serve Frontend
Use any static file server. Simplest options:

**VS Code Live Server** — right-click `index.html` → Open with Live Server

**Python:**
```bash
cd frontend-html
python -m http.server 3000
```

**Node.js:**
```bash
npx serve frontend-html -p 3000
```

Then open: `http://localhost:3000`

---

## 👤 Default Roles

| Role             | Access                                      |
|------------------|---------------------------------------------|
| CUSTOMER         | Shop, cart, wishlist, orders, profile       |
| ADMIN            | Full admin panel, products, orders, reports |
| DELIVERY_PERSON  | Delivery dashboard with Google Maps         |

Register as CUSTOMER via `/register.html`.
Create ADMIN/DELIVERY accounts directly in DB or via Admin panel.

---

## 🔑 API Endpoints Summary

| Module      | Base Path         |
|-------------|-------------------|
| Auth        | `/api/auth`       |
| Products    | `/api/products`   |
| Categories  | `/api/categories` |
| Cart        | `/api/cart`       |
| Orders      | `/api/orders`     |
| Wishlist    | `/api/wishlist`   |
| Reviews     | `/api/reviews`    |
| Admin       | `/api/admin`      |
| Delivery    | `/api/delivery`   |

---

## 📦 Features

- ✅ Dynamic product sizing (S/M/L/XL/28/30/32/34…)
- ✅ Cart for guest + registered users (auto-merge on login)
- ✅ Wishlist
- ✅ Razorpay payment gateway + COD
- ✅ Order tracking with timeline
- ✅ Google Maps delivery tracking
- ✅ Excel inventory + sales reports (Apache POI)
- ✅ Email notifications (order confirm, status update, delivery assignment)
- ✅ Admin dashboard with charts (Chart.js)
- ✅ JWT authentication
- ✅ Role-based access (Admin / Customer / Delivery)
- ✅ Product reviews + ratings
- ✅ Coupon / discount codes
- ✅ Responsive design (mobile-friendly)
