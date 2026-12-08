# Sprint 1 scenario (PXG-063, extended by PXG-064/016/065/021/066/067).
#
# Variables (set by scripts/run-api-scenarios.sh):
#   base_url, admin_email, admin_password  - target environment and admin account
#   run_id, vendor_name                     - unique per run, so the scenario repeats on shared data
#   vendor_local_number                     - 9 digits after +237 (Hurl would read "+237..." as a number)
#
# Covers the whole Sprint 1 path in spec order: admin sets up the vendor and its brand offer ->
# the vendor switches it on and opens -> a client finds it nearby and gets a quote.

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


# 2a. Effective settings (PXG-021). Values depend on the environment; only their consistency is
#     asserted here.
GET {{base_url}}/admin/settings
Authorization: Bearer {{admin_token}}
HTTP 200
[Captures]
radius_max: jsonpath "$.searchRadiusMaxMeters"
[Asserts]
jsonpath "$.searchRadiusMeters" isInteger
jsonpath "$.searchRadiusMeters" >= 1
jsonpath "$.searchRadiusMeters" <= {{radius_max}}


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


# 2c. Brand endpoints reject anonymous calls with a traceable problem
GET {{base_url}}/admin/brands
HTTP 401
[Asserts]
header "Content-Type" contains "application/problem+json"
header "X-Correlation-Id" exists
jsonpath "$.correlationId" isString

POST {{base_url}}/admin/brands
Content-Type: application/json
{ "name": "Any Brand" }
HTTP 401
[Asserts]
header "Content-Type" contains "application/problem+json"
header "X-Correlation-Id" exists
jsonpath "$.correlationId" isString

GET {{base_url}}/admin/vendors/00000000-0000-0000-0000-000000000000/brands
HTTP 401
[Asserts]
header "Content-Type" contains "application/problem+json"
header "X-Correlation-Id" exists
jsonpath "$.correlationId" isString


# 3. Create a vendor; the one-time session token is never cached
POST {{base_url}}/admin/vendors
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "email": "vendor-{{run_id}}@example.test",
  "name": "{{vendor_name}}",
  "phone": {
    "countryCode": "237",
    "number": "{{vendor_local_number}}"
  },
  "latitude": 4.0511,
  "longitude": 9.7679,
  "addressText": "Scenario {{run_id}}, Akwa, Douala",
  "isStation": false,
  "deliveryFeeType": "FIXED",
  "deliveryFeeAmount": {
    "value": 500,
    "currency": "XAF"
  }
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
jsonpath "$.email" == "vendor-{{run_id}}@example.test"
jsonpath "$.phone.countryCode" == "237"
jsonpath "$.phone.number" == "{{vendor_local_number}}"
jsonpath "$.deliveryFeeAmount.value" == 500
jsonpath "$.deliveryFeeAmount.currency" == "XAF"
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
  "email": "vendor-hub-{{run_id}}@example.test",
  "name": "{{vendor_name}} Hub",
  "phone": {
    "countryCode": "237",
    "number": "{{vendor_local_number}}"
  },
  "latitude": 4.0511,
  "longitude": 9.7679,
  "addressText": "Scenario {{run_id}}, Akwa, Douala",
  "isStation": true,
  "deliveryFeeType": "FIXED",
  "deliveryFeeAmount": {
    "value": 750,
    "currency": "XAF"
  }
}
HTTP 204

GET {{base_url}}/admin/vendors/{{vendor_id}}
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$.email" == "vendor-hub-{{run_id}}@example.test"
jsonpath "$.name" == "{{vendor_name}} Hub"
jsonpath "$.deliveryFeeAmount.value" == 750


# 7b. The email is the owning user's identity: another account's email is refused, and the
#     rejected replacement leaves the vendor untouched.
PUT {{base_url}}/admin/vendors/{{vendor_id}}
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "email": "{{admin_email}}",
  "name": "{{vendor_name}} Hijacked",
  "phone": {
    "countryCode": "237",
    "number": "{{vendor_local_number}}"
  },
  "latitude": 4.0511,
  "longitude": 9.7679,
  "addressText": "Scenario {{run_id}}, Akwa, Douala",
  "isStation": true,
  "deliveryFeeType": "FIXED",
  "deliveryFeeAmount": {
    "value": 750,
    "currency": "XAF"
  }
}
HTTP 409
[Asserts]
header "Content-Type" contains "application/problem+json"
jsonpath "$.code" == "PROXIGAZ-409-005"

GET {{base_url}}/admin/vendors/{{vendor_id}}
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "{{vendor_name}} Hub"
jsonpath "$.email" == "vendor-hub-{{run_id}}@example.test"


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


# 8b. The vendor's offers (PXG-016): the admin adds the reference brand switched off and
#     reprices it; the vendor then switches it on and opens its shop (PXG-065); finally the
#     admin removes the offer.
POST {{base_url}}/admin/vendors/{{vendor_id}}/brands
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "brandId": "{{reference_brand_id}}",
  "sizeKg": 12.5,
  "priceWithExchange": {
    "value": 6500,
    "currency": "XAF"
  },
  "priceWithoutExchange": {
    "value": 25000,
    "currency": "XAF"
  },
  "isAvailable": false
}
HTTP 201
[Captures]
vendor_brand_id: jsonpath "$.newId"

GET {{base_url}}/admin/vendors/{{vendor_id}}/brands
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == "{{vendor_brand_id}}"
jsonpath "$[0].vendorId" == "{{vendor_id}}"
jsonpath "$[0].brandName" == "Scenario Reference Brand"
jsonpath "$[0].sizeKg" == 12.5
jsonpath "$[0].isAvailable" == false
jsonpath "$[0].priceWithExchange.value" == 6500
jsonpath "$[0].priceWithExchange.currency" == "XAF"
jsonpath "$[0].warnings" count == 0

POST {{base_url}}/admin/vendors/{{vendor_id}}/brands
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "brandId": "{{reference_brand_id}}",
  "sizeKg": 12.50,
  "priceWithExchange": {
    "value": 7000,
    "currency": "XAF"
  },
  "priceWithoutExchange": {
    "value": 26000,
    "currency": "XAF"
  },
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
  "priceWithExchange": {
    "value": 7000,
    "currency": "XAF"
  },
  "priceWithoutExchange": {
    "value": 25000,
    "currency": "XAF"
  },
  "isAvailable": false
}
HTTP 204

GET {{base_url}}/admin/vendors/{{vendor_id}}/brands
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == "{{vendor_brand_id}}"
jsonpath "$[0].priceWithExchange.value" == 7000

# 8c. Self-service (PXG-065): the vendor sees its offer, switches it on without an end (end of
#     the day in Douala), and toggles its shop; the admin sees the result.
GET {{base_url}}/vendor/brands
Authorization: Bearer {{first_token}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == "{{vendor_brand_id}}"
jsonpath "$[0].isAvailable" == false

PUT {{base_url}}/vendor/brands/{{vendor_brand_id}}/availability
Authorization: Bearer {{first_token}}
Content-Type: application/json
{ "isAvailable": true }
HTTP 204

GET {{base_url}}/vendor/brands
Authorization: Bearer {{first_token}}
HTTP 200
[Asserts]
jsonpath "$[0].isAvailable" == true
jsonpath "$[0].availableUntil" matches "T23:00:00"
jsonpath "$[0].availableUntil" matches "Z$"
jsonpath "$[0].priceWithExchange.value" == 7000
jsonpath "$[0].priceWithExchange.currency" == "XAF"

PUT {{base_url}}/vendor/open-status
Authorization: Bearer {{first_token}}
Content-Type: application/json
{ "isOpenNow": true }
HTTP 204

GET {{base_url}}/vendor/session
Authorization: Bearer {{first_token}}
HTTP 200
[Asserts]
jsonpath "$.isOpenNow" == true

GET {{base_url}}/admin/vendors/{{vendor_id}}
Authorization: Bearer {{admin_token}}
HTTP 200
[Asserts]
jsonpath "$.isOpenNow" == true

# 8d. Public nearby search (PXG-066): no credentials; the open vendor is found by brand name,
#     without its phone number; the response is never cached.
GET {{base_url}}/vendors/nearby
[Query]
lat: 4.0511
lng: 9.7679
brand: scenario reference BRAND
sizeKg: 12.5
HTTP 200
[Asserts]
header "Cache-Control" contains "no-store"
jsonpath "$.radiusMeters" isInteger
jsonpath "$.vendors[*].vendorId" contains "{{vendor_id}}"
body not contains "{{vendor_local_number}}"

GET {{base_url}}/vendors/nearby
[Query]
lat: 0.5
lng: 9.7048
HTTP 400

# 8e. Public quote (PXG-067): no credentials, the exact total, nothing for pickup (the vendor's
#     fee is 750 after the profile update in step 7; the offer was repriced to 7000).
POST {{base_url}}/orders/quote
Content-Type: application/json
{ "brandLinkId": "{{vendor_brand_id}}", "hasEmptyBottle": true, "isPickup": false }
HTTP 200
[Asserts]
header "Cache-Control" contains "no-store"
jsonpath "$.unitPrice.value" == 7000
jsonpath "$.deliveryFee.value" == 750
jsonpath "$.total.value" == 7750
jsonpath "$.total.currency" == "XAF"
jsonpath "$.quotedAt" matches "Z$"

POST {{base_url}}/orders/quote
Content-Type: application/json
{ "brandLinkId": "{{vendor_brand_id}}", "hasEmptyBottle": true, "isPickup": true }
HTTP 200
[Asserts]
jsonpath "$.deliveryFee.value" == 0
jsonpath "$.total.value" == 7000

PUT {{base_url}}/vendor/open-status
Authorization: Bearer {{first_token}}
Content-Type: application/json
{ "isOpenNow": false }
HTTP 204

# Once the shop is closed, the same offer cannot be quoted.
POST {{base_url}}/orders/quote
Content-Type: application/json
{ "brandLinkId": "{{vendor_brand_id}}", "hasEmptyBottle": true, "isPickup": false }
HTTP 409
[Asserts]
jsonpath "$.code" == "PROXIGAZ-409-013"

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
jsonpath "$.content[3].metadata.changedFields" contains "email"
jsonpath "$.content[3].metadata.changedFields" contains "isStation"
jsonpath "$.content[3].metadata.changedFields" contains "deliveryFeeAmount"
jsonpath "$.content[0].adminEmail" == "{{admin_email}}"
body not contains "{{first_token}}"
body not contains "{{second_token}}"
body not contains "vendor-hub-{{run_id}}@example.test"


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
