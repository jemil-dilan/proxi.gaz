# Sprint 1 scenario (PXG-063): admin onboards a vendor and manages its session.
#
# Variables (set by scripts/run-api-scenarios.sh):
#   base_url, admin_email, admin_password  - target environment and admin account
#   run_id, vendor_name                     - unique per run, so the scenario repeats on shared data
#   vendor_local_number                     - 9 digits after +237 (Hurl would read "+237..." as a number)
#
# Still to come when their tasks land (spec order: ... -> set brand + availability -> public nearby -> quote):
#   TODO PXG-065:     the vendor sets its own availability and open status
#   TODO PXG-066:     find the vendor through the public nearby search
#   TODO PXG-067:     request a quote


# 1. Admin login
POST {{base_url}}/admin/auth/login
Content-Type: application/json
{
  "email": "{{admin_email}}",
  "password": "{{admin_password}}"
}
HTTP 200
[Captures]
admin_token: jsonpath "$.accessToken"
[Asserts]
jsonpath "$.tokenType" == "Bearer"
jsonpath "$.expiresIn" > 0


# 2. The token identifies an admin
GET {{base_url}}/admin/auth/me
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$.email" == "{{admin_email}}"
jsonpath "$.roles" contains "admin"


# 2b. The brand catalogue (PXG-064). Brands cannot be deleted, so the scenario uses one fixed
#     brand: created on the first run against an environment (201), already there afterwards (409).
POST {{base_url}}/admin/brands
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{ "name": "Scenario Reference Brand" }
HTTP *
[Asserts]
status toString matches "^(201|409)$"

POST {{base_url}}/admin/brands
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{ "name": "  scenario   REFERENCE brand " }
HTTP 409
[Asserts]
header "Content-Type" contains "application/problem+json"
jsonpath "$.code" == "PROXIGAZ-409-003"

GET {{base_url}}/admin/brands
Authorization: Bearer {{admin_token}}
[Query]
isActive: true
HTTP 200
[Captures]
reference_brand_id: jsonpath "$[?(@.name == 'Scenario Reference Brand')].id"
[Asserts]
jsonpath "$[*].name" contains "Scenario Reference Brand"


# 3. Create a vendor; the one-time session token is never cached
POST {{base_url}}/admin/vendors
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "name": "{{vendor_name}}",
  "phone": "+237{{vendor_local_number}}",
  "latitude": 4.0511,
  "longitude": 9.7679,
  "addressText": "Scenario {{run_id}}, Akwa, Douala",
  "isStation": false,
  "deliveryFeeType": "FIXED",
  "deliveryFeeAmount": 500
}
HTTP 201
[Captures]
vendor_id: jsonpath "$.vendorId"
first_token: jsonpath "$.sessionToken"
[Asserts]
header "Cache-Control" contains "no-store"
jsonpath "$.sessionToken" isString


# 4. The admin sees the vendor and its active session
GET {{base_url}}/admin/vendors/{{vendor_id}}
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "{{vendor_name}}"
jsonpath "$.isActive" == true
jsonpath "$.hasActiveSession" == true


# 5. The vendor list finds it by name
GET {{base_url}}/admin/vendors
Authorization: Bearer {{admin_token}}
[Query]
name: {{run_id}}
HTTP 200
[Asserts]
jsonpath "$.totalElements" == 1
jsonpath "$.content[0].vendorId" == "{{vendor_id}}"


# 6. The vendor signs in with its one-time token
GET {{base_url}}/vendor/session
Authorization: Bearer {{first_token}}
HTTP 200
[Asserts]
jsonpath "$.vendorId" == "{{vendor_id}}"
jsonpath "$.name" == "{{vendor_name}}"
jsonpath "$.isActive" == true


# 7. The admin updates the profile
PUT {{base_url}}/admin/vendors/{{vendor_id}}
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "name": "{{vendor_name}} Hub",
  "phone": "+237{{vendor_local_number}}",
  "latitude": 4.0511,
  "longitude": 9.7679,
  "addressText": "Scenario {{run_id}}, Akwa, Douala",
  "isStation": true,
  "deliveryFeeType": "FIXED",
  "deliveryFeeAmount": 750
}
HTTP 204


# 8. A deactivated vendor is refused, then works again once reactivated
PUT {{base_url}}/admin/vendors/{{vendor_id}}/status
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{ "isActive": false }
HTTP 204

GET {{base_url}}/vendor/session
Authorization: Bearer {{first_token}}
HTTP 403
[Asserts]
header "Content-Type" contains "application/problem+json"
jsonpath "$.code" == "PROXIGAZ-403-002"

PUT {{base_url}}/admin/vendors/{{vendor_id}}/status
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{ "isActive": true }
HTTP 204

GET {{base_url}}/vendor/session
Authorization: Bearer {{first_token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "{{vendor_name}} Hub"


# 8b. The vendor's offers (PXG-016): add the reference brand, reprice it, then remove it.
#     The offer stays switched off: availability is the vendor's job (PXG-065).
POST {{base_url}}/admin/vendors/{{vendor_id}}/brands
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "brandId": "{{reference_brand_id}}",
  "sizeKg": 12.5,
  "priceWithExchange": 6500,
  "priceWithoutExchange": 25000,
  "isAvailable": false
}
HTTP 201
[Captures]
vendor_brand_id: jsonpath "$.id"
[Asserts]
jsonpath "$.vendorId" == "{{vendor_id}}"
jsonpath "$.brandName" == "Scenario Reference Brand"
jsonpath "$.sizeKg" == 12.5
jsonpath "$.isAvailable" == false
jsonpath "$.warnings" count == 0

POST {{base_url}}/admin/vendors/{{vendor_id}}/brands
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "brandId": "{{reference_brand_id}}",
  "sizeKg": 12.50,
  "priceWithExchange": 7000,
  "priceWithoutExchange": 26000,
  "isAvailable": false
}
HTTP 409
[Asserts]
jsonpath "$.code" == "PROXIGAZ-409-004"

PUT {{base_url}}/admin/vendors/{{vendor_id}}/brands/{{vendor_brand_id}}
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "brandId": "{{reference_brand_id}}",
  "sizeKg": 12.5,
  "priceWithExchange": 7000,
  "priceWithoutExchange": 25000,
  "isAvailable": false
}
HTTP 200
[Asserts]
jsonpath "$.id" == "{{vendor_brand_id}}"
jsonpath "$.priceWithExchange" == 7000

GET {{base_url}}/admin/vendors/{{vendor_id}}/brands
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == "{{vendor_brand_id}}"

DELETE {{base_url}}/admin/vendors/{{vendor_id}}/brands/{{vendor_brand_id}}
Authorization: Bearer {{admin_token}}
HTTP 204

GET {{base_url}}/admin/vendors/{{vendor_id}}/brands
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$" count == 0

GET {{base_url}}/admin/audit-log
Authorization: Bearer {{admin_token}}
[Query]
targetType: VENDOR_BRAND
targetId: {{vendor_brand_id}}
HTTP 200
[Asserts]
jsonpath "$.totalElements" == 3
jsonpath "$.content[0].action" == "VENDOR_BRAND_REMOVED"
jsonpath "$.content[1].action" == "VENDOR_BRAND_UPDATED"
jsonpath "$.content[1].metadata.previousPriceWithExchange" == 6500
jsonpath "$.content[1].metadata.priceWithExchange" == 7000
jsonpath "$.content[2].action" == "VENDOR_BRAND_ADDED"


# 9. Rotation issues a new token and invalidates the old one
POST {{base_url}}/admin/vendors/{{vendor_id}}/session
Authorization: Bearer {{admin_token}}
HTTP 201
[Captures]
second_token: jsonpath "$.sessionToken"
[Asserts]
header "Cache-Control" contains "no-store"
jsonpath "$.sessionToken" != "{{first_token}}"

GET {{base_url}}/vendor/session
Authorization: Bearer {{first_token}}
HTTP 401
[Asserts]
jsonpath "$.code" == "PROXIGAZ-401-001"

GET {{base_url}}/vendor/session
Authorization: Bearer {{second_token}}
HTTP 200


# 10. The audit log records every admin action, newest first, without secrets
GET {{base_url}}/admin/audit-log
Authorization: Bearer {{admin_token}}
[Query]
targetType: VENDOR
targetId: {{vendor_id}}
HTTP 200
[Asserts]
jsonpath "$.totalElements" == 5
jsonpath "$.content[0].action" == "VENDOR_SESSION_ROTATED"
jsonpath "$.content[1].action" == "VENDOR_ACTIVATED"
jsonpath "$.content[2].action" == "VENDOR_DEACTIVATED"
jsonpath "$.content[3].action" == "VENDOR_UPDATED"
jsonpath "$.content[4].action" == "VENDOR_CREATED"
jsonpath "$.content[3].metadata.changedFields" contains "name"
jsonpath "$.content[3].metadata.changedFields" contains "isStation"
jsonpath "$.content[3].metadata.changedFields" contains "deliveryFeeAmount"
jsonpath "$.content[0].adminEmail" == "{{admin_email}}"
body not contains "{{first_token}}"
body not contains "{{second_token}}"


# 11. Revocation ends the vendor session
DELETE {{base_url}}/admin/vendors/{{vendor_id}}/session
Authorization: Bearer {{admin_token}}
HTTP 204

GET {{base_url}}/vendor/session
Authorization: Bearer {{second_token}}
HTTP 401
[Asserts]
jsonpath "$.code" == "PROXIGAZ-401-001"


# 12. Admin endpoints reject anonymous calls with a traceable problem
GET {{base_url}}/admin/vendors
HTTP 401
[Asserts]
header "Content-Type" contains "application/problem+json"
header "X-Correlation-Id" exists
jsonpath "$.correlationId" isString
