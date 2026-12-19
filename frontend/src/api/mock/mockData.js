// Fake "database" for mock mode. Lives in memory: a page refresh resets it.
// Demo accounts only; the real seeded accounts belong to Member 1's User Service.
export const users = [
  { userId: 1, fullName: "Demo Customer", email: "customer@dawaa.com", password: "customer123", role: "CUSTOMER" },
  { userId: 2, fullName: "Demo Pharmacist", email: "pharmacist@dawaa.com", password: "pharmacist123", role: "PHARMACIST" },
  { userId: 3, fullName: "Demo Admin", email: "admin@dawaa.com", password: "admin123", role: "ADMIN" },
];

// Same six drugs and fields as Member 2's DataSeeder (catalog-service).
// classification: OTC | PRESCRIPTION_ONLY | CONTROLLED. maxQtyPer30Days only for CONTROLLED.
export const drugs = [
  { id: 1, name: "Panadol 500mg", category: "Pain relief", price: 35.0, classification: "OTC", maxQtyPer30Days: null, stock: 200 },
  { id: 2, name: "Vitamin C 1000mg", category: "Vitamins", price: 60.0, classification: "OTC", maxQtyPer30Days: null, stock: 150 },
  { id: 3, name: "Augmentin 1g", category: "Antibiotics", price: 120.0, classification: "PRESCRIPTION_ONLY", maxQtyPer30Days: null, stock: 80 },
  { id: 4, name: "Concor 5mg", category: "Heart", price: 95.0, classification: "PRESCRIPTION_ONLY", maxQtyPer30Days: null, stock: 60 },
  { id: 5, name: "Tramadol 50mg", category: "Pain relief", price: 150.0, classification: "CONTROLLED", maxQtyPer30Days: 20, stock: 40 },
  { id: 6, name: "Xanax 0.5mg", category: "Anxiety", price: 110.0, classification: "CONTROLLED", maxQtyPer30Days: 30, stock: 0 },
];

// Fields the UI uses from the Prescription Service's JSON. status: PENDING | APPROVED | REJECTED.
// There is no EXPIRED status in the backend: the page computes it from validUntil.
export const prescriptions = [
  { id: 1, customerId: 1, originalFileName: "augmentin.jpg", contentType: "image/jpeg", uploadedAt: "2026-12-01T10:30:00", status: "APPROVED", reviewNote: null, validUntil: "2027-06-30", coveredDrugIds: [3] },
  { id: 2, customerId: 1, originalFileName: "concor.pdf", contentType: "application/pdf", uploadedAt: "2026-09-20T09:00:00", status: "APPROVED", reviewNote: null, validUntil: "2026-10-01", coveredDrugIds: [4] },
  { id: 3, customerId: 1, originalFileName: "blurry-scan.png", contentType: "image/png", uploadedAt: "2026-12-10T14:05:00", status: "REJECTED", reviewNote: "The image is too blurry to read. Please upload a clearer photo.", validUntil: null, coveredDrugIds: [] },
  // two pending prescriptions of another customer (id 99), so the pharmacist queue is not empty
  { id: 4, customerId: 99, originalFileName: "panadol-extra.jpg", contentType: "image/jpeg", uploadedAt: "2026-12-17T16:20:00", status: "PENDING", reviewNote: null, validUntil: null, coveredDrugIds: [] },
  { id: 5, customerId: 99, originalFileName: "heart-medicine.png", contentType: "image/png", uploadedAt: "2026-12-18T09:40:00", status: "PENDING", reviewNote: null, validUntil: null, coveredDrugIds: [] },
];
// Next steps add: cart, orders, auditLog ...