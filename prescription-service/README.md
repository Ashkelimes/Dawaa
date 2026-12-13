# prescription-service (port 8083)
Prescription upload (JPG/PNG/PDF, 5 MB), pharmacist queue, approve/reject, coverage check, audit log. Endpoints: `contracts/api-contracts.md`.

Run and test like `catalog-service` (build `dawaa-common` first). Images are stored in `uploads/` (git-ignored).

TEMPORARY, to delete when Member 1 delivers the shared versions in `dawaa-common`:
`aspect/RoleAuthorizationAspect`, `aspect/ComplianceAuditAspect`, `model/AuditRecord` (and its repository/service).
