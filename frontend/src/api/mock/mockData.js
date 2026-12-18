// Fake "database" for mock mode. Lives in memory: a page refresh resets it.
// Demo accounts only; the real seeded accounts belong to Member 1's User Service.
export const users = [
  { userId: 1, fullName: "Demo Customer", email: "customer@dawaa.com", password: "customer123", role: "CUSTOMER" },
  { userId: 2, fullName: "Demo Pharmacist", email: "pharmacist@dawaa.com", password: "pharmacist123", role: "PHARMACIST" },
  { userId: 3, fullName: "Demo Admin", email: "admin@dawaa.com", password: "admin123", role: "ADMIN" },
];
// Next steps add: drugs, prescriptions, cart, orders, auditLog ...