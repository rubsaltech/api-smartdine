"""
SmartDine end-to-end walkthrough: registers a restaurant from scratch and drives
one order through every app's API, printing the IDs/credentials each React app needs.

Usage:  python scripts/e2e-walkthrough.py [--api http://localhost:8081] [--suffix demo1]

Re-runnable: pass a new --suffix each time (emails must be unique platform-wide).
Only uses the Python standard library.
"""
import argparse
import json
import sys
import urllib.error
import urllib.request
import uuid

parser = argparse.ArgumentParser()
parser.add_argument("--api", default="http://localhost:8081")
parser.add_argument("--suffix", default=uuid.uuid4().hex[:6])
args = parser.parse_args()
API = args.api.rstrip("/")
S = args.suffix


def call(method, path, body=None, token=None, expect_ok=True):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(API + path, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req) as resp:
            raw = resp.read().decode()
            return resp.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        if expect_ok:
            print(f"\n  FAILED {method} {path} -> {e.code}\n  {raw}")
            sys.exit(1)
        return e.code, raw


def step(title):
    print(f"\n== {title}")


def login(email, password, branch_id=None):
    body = {"email": email, "password": password}
    if branch_id:
        body["branchId"] = branch_id
    return call("POST", "/auth/login", body)[1]["accessToken"]


PW = "Password123!"

step("1. Platform admin logs in (seeded by Flyway V3)")
admin = login("platform-admin@smartdine.local", "ChangeMe123!")
print("  ok")

step("2. Register the restaurant (tenant) + its Owner")
owner_email = f"owner-{S}@demo.local"
tenant = call("POST", "/api/tenants", {
    "name": f"Demo Restaurant {S}", "legalName": "Demo Restaurant SL", "taxId": "B12345678",
    "ownerEmail": owner_email, "ownerFullName": "Olivia Owner", "ownerPassword": PW}, admin)[1]
tenant_id = tenant["id"]
print("  tenantId =", tenant_id)

step("3. Owner logs in and creates a branch")
owner = login(owner_email, PW)
branch = call("POST", "/api/branches", {"name": "Centro", "timezone": "Europe/Madrid",
                                         "currency": "EUR", "address": "Calle Mayor 1, Madrid"}, owner)[1]
branch_id = branch["id"]
print("  branchId =", branch_id)

step("4. Owner invites staff (branch-scoped)")
staff = {}
for role, name in [("MANAGER", "Mia Manager"), ("CASHIER_WAITER", "Carl Cashier"), ("CHEF", "Chen Chef")]:
    email = f"{role.lower().replace('_', '')}-{S}@demo.local"
    call("POST", "/api/users", {"email": email, "fullName": name, "initialPassword": PW,
                                "role": role, "branchId": branch_id}, owner)
    staff[role] = email
    print(f"  {role:15} {email}")

step("5. Tables, devices, delivery zone")
table = call("POST", f"/api/branches/{branch_id}/tables", {"name": "T1", "seats": 4}, owner)[1]
call("POST", f"/api/branches/{branch_id}/tables", {"name": "T2", "seats": 2}, owner)
devices = {}
for dtype, name in [("TILL", "Till 1"), ("KIOSK", "Kiosk 1"), ("KDS", "Kitchen screen"), ("QUEUE", "Queue screen")]:
    d = call("POST", "/api/devices", {"branchId": branch_id, "deviceType": dtype, "name": name}, owner)[1]
    devices[dtype] = d
    print(f"  {dtype:6} deviceId={d['deviceId']}  secret={d['secret']}")
call("POST", f"/api/branches/{branch_id}/delivery-zones", {
    "name": "Centro 28001-28005", "postalCodes": ["28001", "28002", "28003", "28004", "28005"],
    "feeMinor": 250, "minimumOrderMinor": 1000, "etaMinutes": 35, "active": True}, owner)
print("  zone: 28001-28005, fee 2.50, min 10.00")

step("6. Menu: categories, products, modifiers -> publish -> branch prices")
burgers = call("POST", "/api/menu/categories", {"name": "Burgers", "sortOrder": 1}, owner)[1]
drinks = call("POST", "/api/menu/categories", {"name": "Drinks", "sortOrder": 2}, owner)[1]
burger = call("POST", "/api/menu/products", {
    "categoryId": burgers["id"], "name": "Classic Burger", "description": "Beef, cheddar, pickles",
    "allergens": ["gluten", "milk"], "basePriceMinor": 950, "defaultStation": "GRILL"}, owner)[1]
cola = call("POST", "/api/menu/products", {
    "categoryId": drinks["id"], "name": "Cola", "basePriceMinor": 250, "defaultStation": "BAR"}, owner)[1]
doneness = call("POST", "/api/menu/modifier-groups", {
    "productIds": [burger["id"]], "name": "Cooking", "minSelect": 1, "maxSelect": 1, "required": True}, owner)[1]
medium = call("POST", "/api/menu/modifier-options", {"modifierGroupId": doneness["id"], "name": "Medium",
                                                       "priceDeltaMinor": 0}, owner)[1]
call("POST", "/api/menu/modifier-options", {"modifierGroupId": doneness["id"], "name": "Well done",
                                             "priceDeltaMinor": 0}, owner)
call("POST", "/api/menu/draft/publish", None, owner)
for p, price in [(burger, 950), (cola, 250)]:
    call("PUT", "/api/menu/branch-settings", {
        "branchId": branch_id, "productId": p["id"], "priceMinor": price, "taxRateBps": 1000,
        "tillEnabled": True, "kioskEnabled": True, "onlineEnabled": True, "soldOut": False}, owner)
menu = call("GET", f"/api/public/branches/{branch_id}/menu?channel=TILL")[1]
print("  published; public TILL menu has", sum(len(c.get("products", [])) for c in menu.get("categories", [])),
      "products")

step("7. POS: cashier logs in, opens shift, dine-in order on T1, fires, pays cash, closes")
cashier = login(staff["CASHIER_WAITER"], PW)
shift = call("POST", "/api/shifts", {"registerDeviceId": devices["TILL"]["deviceId"],
                                      "openingFloatMinor": 10000}, cashier)[1]
order = call("POST", "/api/orders", {
    "branchId": branch_id, "source": "POS", "fulfillmentType": "DINE_IN", "tableId": table["id"],
    "items": [{"productId": burger["id"], "quantity": 2, "modifierOptionIds": [medium["id"]]},
              {"productId": cola["id"], "quantity": 2}]}, cashier)[1]
print(f"  order token {order['token']}  total {order['totalMinor'] / 100:.2f}")
call("POST", f"/api/orders/{order['id']}/fire", {}, cashier)

step("8. Kitchen: chef sees tickets, marks items PREPARING -> READY")
chef = login(staff["CHEF"], PW)
tickets = call("GET", f"/api/kitchen/branches/{branch_id}/tickets", token=chef)[1]
print("  open tickets:", len(tickets), "stations:", sorted({t["station"] for t in tickets}))
for item in call("GET", f"/api/orders/{order['id']}", token=cashier)[1]["items"]:
    for status in ("PREPARING", "READY"):
        call("PATCH", f"/api/kitchen/items/{item['id']}/status", {"status": status}, chef)
queue = call("GET", f"/api/public/branches/{branch_id}/queue")[1]
print("  queue display:", queue)

step("9. Cashier takes cash, completes order, closes shift")
call("POST", f"/api/orders/{order['id']}/payments", {
    "idempotencyKey": str(uuid.uuid4()), "provider": "CASH", "amountMinor": order["totalMinor"],
    "status": "APPROVED"}, cashier)
call("POST", f"/api/orders/{order['id']}/complete", None, cashier)
closed = call("POST", f"/api/shifts/{shift['id']}/close",
              {"countedCashMinor": 10000 + order["totalMinor"]}, cashier)[1]
print(f"  expected {closed['expectedCashMinor'] / 100:.2f}  counted {closed['countedCashMinor'] / 100:.2f}"
      f"  variance {closed['varianceMinor'] / 100:.2f}")

step("10. Online: guest places a delivery order, cashier accepts (fires to kitchen)")
online = call("POST", "/api/public/orders", {
    "branchId": branch_id, "source": "ONLINE", "fulfillmentType": "DELIVERY",
    "customerName": "Gina Guest", "customerPhone": "600111222", "idempotencyKey": str(uuid.uuid4()),
    "delivery": {"address": "Calle Luna 5", "contactName": "Gina Guest", "contactPhone": "600111222",
                 "postalCode": "28004"},
    "items": [{"productId": burger["id"], "quantity": 2, "modifierOptionIds": [medium["id"]]}]})[1]
print("  status:", online["status"])
call("POST", f"/api/orders/{online['id']}/accept", None, cashier)
track = call("GET", f"/api/public/orders/{online['id']}/track?phone=600111222")[1]
print("  customer tracking:", track["status"])

step("11. Kiosk: device logs in, orders takeaway, pays by card, fires")
kiosk = call("POST", "/auth/device-login", {"deviceId": devices["KIOSK"]["deviceId"],
                                           "secret": devices["KIOSK"]["secret"]})[1]["accessToken"]
k_order = call("POST", "/api/orders", {
    "branchId": branch_id, "source": "KIOSK", "fulfillmentType": "TAKEAWAY",
    "items": [{"productId": cola["id"], "quantity": 1}]}, kiosk)[1]
code, _ = call("POST", f"/api/orders/{k_order['id']}/fire", {}, kiosk, expect_ok=False)
print("  fire before payment ->", code, "(expected 409)")
call("POST", f"/api/orders/{k_order['id']}/payments", {
    "idempotencyKey": str(uuid.uuid4()), "provider": "CARD_TERMINAL", "amountMinor": k_order["totalMinor"],
    "status": "APPROVED", "providerReference": "SIM-123"}, kiosk)
call("POST", f"/api/orders/{k_order['id']}/fire", {}, kiosk)
print("  kiosk token", k_order["token"], "fired after payment")

print(f"""
=====================================================================
ALL STEPS PASSED. Use these in the React apps:

  Back office  http://localhost:3005   {owner_email} / {PW}
  POS          http://localhost:3001   {staff['CASHIER_WAITER']} / {PW}   (pick register "Till 1")
  Kitchen      http://localhost:3003/?branchId={branch_id}   {staff['CHEF']} / {PW}
  Queue        http://localhost:3004/?branchId={branch_id}
  Kiosk        http://localhost:3002/?branchId={branch_id}
               setup screen: deviceId={devices['KIOSK']['deviceId']}
                             secret={devices['KIOSK']['secret']}
  Online web   http://localhost:3006/?tenantId={tenant_id}   (delivery postcode 28001-28005)
=====================================================================""")
