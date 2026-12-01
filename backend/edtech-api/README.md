# EduStore Backend

## Local setup

The API uses Java 21, the Maven Wrapper, MySQL 8, and Flyway. It reads database settings from `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`, and the JWT signing key from `JWT_SECRET_BASE64`. The JWT value must be Base64 encoding of at least 32 cryptographically random bytes; `JwtService` decodes it before configuring the existing HMAC signing algorithm. There are no production defaults for the database credentials or JWT key.

Ensure the existing MySQL development database `edtech_store` is available on `localhost:3306` and that the configured application user can connect to it. Flyway applies the existing migrations on startup; this setup does not require resetting or reseeding the database. `.env.example` documents variable names and placeholders, but Spring Boot does not load that file automatically. For a PowerShell session, configure the variables before running Maven:

```powershell
cd D:\Projects\edtech-store\backend\edtech-api
$env:DB_URL = 'jdbc:mysql://localhost:3306/edtech_store?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata'
$env:DB_USERNAME = 'edtech_user'
$secureDbPassword = Read-Host 'Local MySQL password' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secureDbPassword).Password
$jwtBytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
    $rng.GetBytes($jwtBytes)
    $env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($jwtBytes)
}
finally {
    $rng.Dispose()
    [Array]::Clear($jwtBytes, 0, $jwtBytes.Length)
}
Remove-Variable secureDbPassword, jwtBytes, rng
```

The generated JWT key is held only in the current PowerShell process environment; generate a new one for another session, noting that tokens signed by a previous key will no longer validate. For stable local tokens across restarts, store a generated key in a private local environment-variable store, never in source control or `.env.example`. The database password is prompted securely rather than placed in the command history.

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

## Optional demo data seed

Demo data is created only when the `demo-seed` Spring profile is explicitly active. The seed is additive and transactional: it reuses the reserved natural keys, never deletes or changes existing records, and stops if reserved demo data has an incompatible configuration. Run it sequentially; concurrent seed invocations are not supported. Re-running it is safe when the seeded configuration has not been changed.

Before seeding, configure the regular database/JWT variables above and supply these six environment variables to the backend process:

- `DEMO_ADMIN_EMAIL` and `DEMO_ADMIN_PASSWORD`
- `DEMO_STUDENT_ONE_EMAIL` and `DEMO_STUDENT_ONE_PASSWORD`
- `DEMO_STUDENT_TWO_EMAIL` and `DEMO_STUDENT_TWO_PASSWORD`

The passwords must meet the existing registration constraints (8–72 characters, at most 72 UTF-8 bytes). The seeder BCrypt-encodes new account passwords. Existing accounts with the expected role are reused without changing their password or profile; an account with the wrong role or inactive status stops the seed. Supply passwords privately and retain them in a secure local place; never commit them or put real values in `.env.example`.

In PowerShell, from the backend directory, enter account values without placing passwords in command history, then start with the seed profile:

```powershell
$env:DEMO_ADMIN_EMAIL = Read-Host 'Demo admin email'
$secret = Read-Host 'Demo admin password' -AsSecureString
$env:DEMO_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
Remove-Variable secret

$env:DEMO_STUDENT_ONE_EMAIL = Read-Host 'Demo student one email'
$secret = Read-Host 'Demo student one password' -AsSecureString
$env:DEMO_STUDENT_ONE_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
Remove-Variable secret

$env:DEMO_STUDENT_TWO_EMAIL = Read-Host 'Demo student two email'
$secret = Read-Host 'Demo student two password' -AsSecureString
$env:DEMO_STUDENT_TWO_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
Remove-Variable secret

$env:SPRING_PROFILES_ACTIVE = 'demo-seed'
.\mvnw.cmd spring-boot:run
```

The runner seeds one `EduStore Demo Board 20B`, two classes (9 and 10), three subjects (Mathematics and Science in class 9; English in class 10), and five active chapters per subject. It creates four active products with prices in paise: a 4,900-paise chapter product mapped to Mathematics chapter 1, a 19,900-paise Mathematics subject product for the upgrade flow, a 29,900-paise monthly pass mapped to class 9 (30 days), and a 99,900-paise annual pass mapped to class 10 (365 days). It creates no orders, payments, webhook events, coupons, redemptions, or entitlements, and does not create PDF files.

The demo sequence can use Student One to buy the chapter and then the subject upgrade; Student Two can demonstrate a failed monthly-pass payment followed by a successful retry, then purchase the annual pass for the other class. After stopping the seeded run with Ctrl+C, start the normal backend without the seed profile:

```powershell
Remove-Item Env:SPRING_PROFILES_ACTIVE
Remove-Item Env:DEMO_ADMIN_EMAIL, Env:DEMO_ADMIN_PASSWORD, Env:DEMO_STUDENT_ONE_EMAIL, Env:DEMO_STUDENT_ONE_PASSWORD, Env:DEMO_STUDENT_TWO_EMAIL, Env:DEMO_STUDENT_TWO_PASSWORD
.\mvnw.cmd spring-boot:run
```

The seeded catalogue and accounts remain in the database. `demo-seed` is opt-in and should not be used concurrently by multiple backend processes.

Configure these optional Razorpay Test Mode variables in the backend process to enable payment operations:

- `RAZORPAY_KEY_ID` — public Razorpay test key; returned by the authenticated create-payment endpoint for the browser checkout client.
- `RAZORPAY_KEY_SECRET` — backend-only credential used for Razorpay API calls and payment-signature verification.
- `RAZORPAY_WEBHOOK_SECRET` — backend-only secret configured for the Razorpay webhook endpoint.

Do not commit credentials, log them, or send either Razorpay secret to Angular/Flutter. The API starts if Razorpay variables are empty, but payment operations return a configuration error until they are provided. Flyway applies `V4__payment_lifecycle.sql` after V1–V3. It adds a nullable checkout expiry, provider receipt/capture/failure metadata, and uniqueness constraints for provider orders/receipts and order-item chapter grants. Existing orders receive no expiry value and remain unchanged; new checkout orders are payable for 24 hours.

## Admin chapter PDF management

Admins can upload or replace a chapter PDF and set its free/locked status at `POST /api/v1/admin/chapters/{chapterId}/pdf` using `multipart/form-data` fields `file` (optional when only changing access status) and `free` (`true` for free, `false` for locked). The endpoint requires an authenticated ADMIN JWT. Uploaded content is checked for a PDF header and end marker, limited to 20 MiB by default, stored under `CHAPTER_PDF_STORAGE_DIR` (default `./uploads/chapters`, outside the frontend static resources), and referenced in the existing chapter metadata by a generated filename. Replacing a PDF leaves the prior file on disk; changing only the free/locked flag does not replace the file.

Students read notes through `GET /api/v1/chapters/{chapterId}/content` with their JWT. Free chapters are available to authenticated students; locked chapters require an active, unexpired entitlement for the authenticated email. The API returns the PDF inline without exposing its filesystem path or a public file URL. The Angular reader is available at `/reader/{chapterId}` and linked from accessible My Library entries.

## Payment API

All payment operations use INR and the persisted `orders.total_paise`; the client does not submit an amount. New checkouts store an inclusive-GST payable total, and the payment amount is that persisted total.

Create or reuse an open provider order (authenticated):

```http
POST /api/v1/payments/create-order
Authorization: Bearer <JWT>
Content-Type: application/json

{"orderId":123}
```

The response contains the local `paymentId`, EduStore order ID, Razorpay order ID, server-selected paise amount, `INR`, public key ID, and payment status. Repeated requests reuse an active payment attempt; a failed attempt can be retried with a new provider order.

Example response:

```json
{
  "paymentId": 10,
  "eduStoreOrderId": 123,
  "razorpayOrderId": "order_xxxxx",
  "amountPaise": 4800,
  "currency": "INR",
  "keyId": "rzp_test_xxxxx",
  "status": "CREATED"
}
```

Verify a checkout callback (authenticated):

```http
POST /api/v1/payments/verify
Authorization: Bearer <JWT>
Content-Type: application/json

{
  "paymentId":10,
  "razorpayOrderId":"order_xxxxx",
  "razorpayPaymentId":"pay_xxxxx",
  "razorpaySignature":"<signature-from-razorpay>"
}
```

The backend verifies the HMAC, retrieves the payment from Razorpay, and checks its provider order, amount, and currency. Configure Razorpay Test Mode for automatic capture or ensure authorized payments are subsequently captured; authorized or pending payments do not issue access.

Example captured response:

```json
{
  "paymentId": 10,
  "eduStoreOrderId": 123,
  "razorpayPaymentId": "pay_xxxxx",
  "status": "CAPTURED",
  "orderStatus": "PAID",
  "captured": true
}
```

Configure Razorpay to send `payment.captured`, `payment.failed`, `payment.authorized`, and `order.paid` to `POST /api/v1/payments/webhook`. The endpoint is the only public payment route and validates `X-Razorpay-Signature` over the exact request bytes and requires `X-Razorpay-Event-Id`. Events are durably stored and deduplicated; processing failures remain retryable and are returned as server errors. A successfully verified delivery returns `204 No Content`; invalid signatures return `400`.

Captured chapter, subject, bundle, and pass products use the existing `ProductService` expansion. Monthly and annual pass grants expire at capture time plus 30 and 365 days. Grant records are linked to order items and protected by a database uniqueness constraint.

## Coupon behavior

Coupon redemption currently occurs during checkout creation, not after successful payment. This payment batch intentionally does not change that established behavior; an unpaid/expired checkout can therefore already have consumed its coupon usage.

## Local manual flow

1. Start MySQL and the backend with the environment variables configured in the process environment; keep the two Razorpay secrets off the command line and out of source control.
2. Log in using the existing API and put the returned access token into `$token` in PowerShell.
3. Create an authenticated checkout order, then initiate its payment. Use the returned `razorpayOrderId`, `amountPaise`, and public `keyId` with Razorpay's Test Mode checkout client; frontend implementation is outside this backend batch.
4. Submit the callback values and returned local `paymentId` to `/api/v1/payments/verify`. Confirm that only `CAPTURED` results mark the EduStore order `PAID` and create entitlements.
5. In Razorpay's webhook configuration, point the enabled test events to a reachable HTTPS endpoint forwarding to `/api/v1/payments/webhook`; confirm duplicate deliveries do not create duplicate grants.

Example authenticated requests, using placeholders rather than credentials:

```powershell
$headers = @{ Authorization = "Bearer $token" }
$checkout = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/v1/checkout' -Headers $headers -ContentType 'application/json' -Body '{"productIds":[1]}'
$payment = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/v1/payments/create-order' -Headers $headers -ContentType 'application/json' -Body (@{ orderId = $checkout.orderId } | ConvertTo-Json)
```

The callback must come from a successful Razorpay Test Mode checkout; do not fabricate provider IDs or signatures. Webhook delivery testing requires a publicly reachable HTTPS tunnel or deployed test endpoint.