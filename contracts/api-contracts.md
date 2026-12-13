# API contracts (agree here BEFORE coding; change only via PR approved by the affected owners)

Ports: eureka 8761, gateway 8080, user 8081, catalog 8082, prescription 8083, order 8084, payment-gateway 8085, frontend 5173.
The Gateway validates the JWT and forwards `X-User-Id` and `X-User-Role` (CUSTOMER | PHARMACIST | ADMIN). Services trust these headers.
Every response carries `X-Aspect-Trace` (e.g. `RoleAuthorization: passed, Prescription: blocked`).
Refusals: HTTP 403/409/422 with JSON `{ "reason": "NO_PRESCRIPTION | LIMIT_REACHED | NO_STOCK | FORBIDDEN | ..." , "message": "..." }`.

## User Service (Member 1)
- POST /auth/register {fullName,email,password} -> 201
- POST /auth/login {email,password} -> {token, role, userId}  (JWT, 60 min)

## Catalog Service (Member 2)
- GET  /drugs?name=&category= -> [Drug]   (public)
- GET  /drugs/{id} -> Drug
- POST /drugs , PUT /drugs/{id}   (ADMIN)  Drug = {id,name,category,price,classification: OTC|PRESCRIPTION_ONLY|CONTROLLED, maxQtyPer30Days, stock}
- PUT  /drugs/{id}/stock {quantity} (ADMIN)
- POST /stock/reserve {orderRef, items:[{drugId,qty}]} -> 200 | 409 (all or nothing)
- POST /stock/release {orderRef}

## Prescription Service (Member 2)
- POST /prescriptions (multipart image JPG/PNG/PDF <=5MB) (CUSTOMER) -> status PENDING
- GET  /prescriptions/mine (CUSTOMER)
- GET  /prescriptions/pending (PHARMACIST, oldest first); GET /prescriptions/{id}/image (owner or PHARMACIST)
- POST /prescriptions/{id}/approve {drugIds, validUntil} ; POST /prescriptions/{id}/reject {note} (PHARMACIST)
- GET  /prescriptions/coverage?userId=&drugId= -> {covered: true|false}   (internal, used by PrescriptionAspect)
- GET  /audit?from=&to=&action= (ADMIN)   AuditRecord = {actor,role,action,target,timestamp}

## Order Service (Member 3)
- GET /cart ; POST /cart/items {drugId,qty} ; DELETE /cart/items/{drugId}
- POST /checkout {address} -> Order
- GET /orders/mine ; GET /orders/history/{userId}/{drugId}?days=30 (internal, DispensingLimitAspect)
- GET /audit?from=&to=&action= (ADMIN)

## Mock Payment Gateway (Member 3)
- POST /charge {orderRef, amount} -> {success, transactionRef}; idempotent per orderRef (PGW-2); failure share set by `gateway.failure-rate`.
