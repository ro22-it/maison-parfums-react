#!/usr/bin/env python3
"""Проверка ключевого сценария API на временной чистой PostgreSQL."""

import json
import sys
import urllib.error
import urllib.request
from datetime import datetime, timedelta
from zoneinfo import ZoneInfo


base_url = sys.argv[1]


def request(method, path, body=None, token=None):
    data = json.dumps(body).encode() if body is not None else None
    headers = {"Accept": "application/json"}
    if data is not None:
        headers["Content-Type"] = "application/json"
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(base_url + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=15) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        raw = error.read()
        return error.code, json.loads(raw) if raw else None


status, catalog = request("GET", "/api/v1/perfumes?page=0&size=1")
assert status == 200 and catalog["totalElements"] == 1696
status, profiles = request("GET", "/api/v1/perfume-profiles")
assert status == 200
ranked = sorted((item["profile"] for item in profiles if "popularityRank" in item["profile"]),
                key=lambda profile: profile["popularityRank"])
assert [item["popularityRank"] for item in ranked] == list(range(1, 1501))
assert len({item["sourceId"] for item in ranked}) == 1500
assert all(left["votes"] >= right["votes"] for left, right in zip(ranked, ranked[1:]))
assert all(item["sourceUrl"].endswith(f"-{item['sourceId']}.html") for item in ranked)
by_source = {item["sourceId"]: item for item in ranked}
assert by_source[12426]["vols"] == [30, 50, 80]
assert by_source[2056]["vols"] == [50, 100]
assert sum(bool(item.get("vols")) for item in ranked) >= 810
status, first = request("GET", "/api/v1/perfumes/catalog")
assert status == 200 and first["totalElements"] == 1696
assert [row["profile"]["popularityRank"] for row in first["items"]] == list(range(1, 13))
status, second = request("GET", "/api/v1/perfumes/catalog?page=1")
assert [row["profile"]["popularityRank"] for row in second["items"]] == list(range(13, 25))
status, grouped_cards = request("GET", "/api/v1/perfumes/catalog?ids=10,3,10")
assert [row["perfume"]["id"] for row in grouped_cards["items"]] == [10, 3]
status, similar = request("GET", "/api/v1/perfumes/catalog?similar=3&size=8")
assert len(similar["items"]) == 8 and all(row["perfume"]["id"] != 3 for row in similar["items"])
status, options = request("GET", "/api/v1/perfumes/options")
assert "Древесный" in options["families"] and "Dior" in options["brands"] and options["notes"]
status, search = request("GET", "/api/v1/perfumes/catalog?query=Prada%20Candy")
assert any(row["profile"].get("sourceId") == 12426 for row in search["items"])
status, _ = request("GET", "/api/v1/perfumes/catalog?size=101")
assert status == 400
assert by_source[72158]["conc"] == "EDP"
assert by_source[1834]["vols"] == [50, 100]
assert by_source[913]["occSource"] == "community" and "e" in by_source[913]["occ"]
catalog_ids = []
for page in range((catalog["totalElements"] + 99) // 100):
    status, result = request("GET", f"/api/v1/perfumes?page={page}&size=100&sort=createdAt&direction=desc")
    assert status == 200
    catalog_ids.extend(item["id"] for item in result["content"])
assert len(catalog_ids) == len(set(catalog_ids)) == catalog["totalElements"]
status, perfume = request("GET", "/api/v1/perfumes/3")
assert status == 200 and perfume["availableQuantity"] == 10
status, offers = request("GET", "/api/v1/perfumes/3/offers")
assert status == 200 and any(
    offer["storeName"] == "Рив Гош" and offer["priceCondition"] == "По золотой карте"
    for offer in offers
)

status, grouped = request("GET", "/api/v1/perfumes/offers?ids=3,10,3")
assert status == 200 and set(grouped) == {"3", "10"}
assert {item["id"] for item in grouped["3"]} == {item["id"] for item in offers}
assert grouped["10"] == []
status, _ = request("GET", "/api/v1/perfumes/offers?ids=" + ",".join(map(str, range(1, 102))))
assert status == 400

status, customer = request("POST", "/api/v1/auth/register", {
    "email": "qa-clean@maison.test", "password": "test-password-123", "displayName": "Тестовый покупатель"
})
assert status == 201 and customer["role"] == "CUSTOMER"
customer_token = customer["token"]
status, _ = request("GET", "/api/v1/inventory", token=customer_token)
assert status == 403
status, _ = request("POST", "/api/v1/offers/sync", token=customer_token)
assert status == 403
status, _ = request("PUT", "/api/v1/favorites/3", token=customer_token)
assert status == 200
status, favorites = request("GET", "/api/v1/favorites", token=customer_token)
assert status == 200 and any(item["id"] == 3 for item in favorites)
status, _ = request("DELETE", "/api/v1/favorites/3", token=customer_token)
assert status == 200
status, favorites = request("GET", "/api/v1/favorites", token=customer_token)
assert status == 200 and not any(item["id"] == 3 for item in favorites)
status, review = request("POST", "/api/v1/perfumes/3/reviews", {
    "rating": 5, "reviewText": "Отличный аромат для проверки"
}, customer_token)
assert status == 201 and review["rating"] == 5
status, reviews = request("GET", "/api/v1/perfumes/3/reviews")
assert status == 200 and any(item["id"] == review["id"] for item in reviews["reviews"])

status, manager = request("POST", "/api/v1/auth/login", {
    "email": "manager@maison.test", "password": "manager123"
})
assert status == 200 and manager["role"] == "MANAGER"
manager_token = manager["token"]
status, delivery = request("POST", "/api/v1/deliveries", {
    "supplierId": 1, "deliveryNumber": "CLEAN-TEST-1", "deliveredAt": datetime.now(ZoneInfo("Europe/Moscow")).date().isoformat(),
    "items": [{"perfumeId": 3, "quantity": 2, "unitCost": 1000, "shelfLifeDays": 5}]
}, manager_token)
assert status == 201 and delivery["items"][0]["quantity"] == 2
batch_id = delivery["items"][0]["batchId"]
status, earlier = request("GET", "/api/v1/inventory/expiring?days=4", token=manager_token)
assert status == 200 and not any(item["batchId"] == batch_id for item in earlier)
status, expiring = request("GET", "/api/v1/inventory/expiring?days=5", token=manager_token)
assert status == 200 and any(
    item["batchId"] == batch_id and item["quantityAvailable"] == 2 and item["daysUntilExpiration"] == 5 for item in expiring
)
status, perfume = request("GET", "/api/v1/perfumes/3")
assert status == 200 and perfume["availableQuantity"] == 12
offer_body = {
    "perfumeId": 10, "storeId": 2, "volumeMl": 100, "price": 7200,
    "currency": "RUB", "productUrl": "https://goldapple.ru/clean-test-perfume"
}
status, new_offer = request("POST", "/api/v1/offers", offer_body, manager_token)
assert status == 201 and new_offer["price"] == 7200
status, updated_offer = request("POST", "/api/v1/offers", {
    **offer_body, "price": 7100, "priceCondition": "По карте"
}, manager_token)
assert status == 201 and updated_offer["id"] == new_offer["id"]
status, perfume_offers = request("GET", "/api/v1/perfumes/10/offers")
assert status == 200 and len([item for item in perfume_offers if item["id"] == new_offer["id"]]) == 1
assert any(item["id"] == new_offer["id"] and item["priceCondition"] == "По карте"
           and item["price"] == 7100 for item in perfume_offers)
for invalid_url in ("https://example.test/perfume", "https://goldapple.ru/"):
    status, _ = request("POST", "/api/v1/offers", {
        **offer_body, "productUrl": invalid_url
    }, manager_token)
    assert status == 400
status, sync_result = request("POST", "/api/v1/offers/sync", token=manager_token)
assert status == 200 and sync_result["configuredStores"] == 0
status, sync_runs = request("GET", "/api/v1/offers/sync-runs", token=manager_token)
assert status == 200 and len(sync_runs) >= 1 and sync_runs[0]["configuredStores"] == 0

status, order = request("POST", "/api/v1/orders", {
    "items": [{"perfumeId": 3, "quantity": 1}]
}, customer_token)
assert status == 201 and order["status"] == "NEW" and order["totalAmount"] == 11990
status, customer_orders = request("GET", "/api/v1/orders", token=customer_token)
assert status == 200 and any(item["id"] == order["id"] for item in customer_orders)
status, perfume = request("GET", "/api/v1/perfumes/3")
assert status == 200 and perfume["availableQuantity"] == 11
status, expiring = request("GET", "/api/v1/inventory/expiring?days=5", token=manager_token)
assert status == 200 and any(
    item["batchId"] == batch_id and item["quantityAvailable"] == 1 for item in expiring
)

status, cancelled = request("PATCH", f"/api/v1/orders/{order['id']}/status", {
    "status": "CANCELLED"
}, manager_token)
assert status == 200 and cancelled["status"] == "CANCELLED"
status, perfume = request("GET", "/api/v1/perfumes/3")
assert status == 200 and perfume["availableQuantity"] == 12
status, expiring = request("GET", "/api/v1/inventory/expiring?days=5", token=manager_token)
assert status == 200 and any(
    item["batchId"] == batch_id and item["quantityAvailable"] == 2 and item["daysUntilExpiration"] == 5 for item in expiring
)
status, movements = request("GET", "/api/v1/inventory/movements", token=manager_token)
assert status == 200 and any(
    item["type"] == "DELIVERY" and item["reference"] == "CLEAN-TEST-1" for item in movements
)
assert status == 200 and any(
    item["type"] == "ORDER" and item["reference"] == f"Заказ №{order['id']}"
    for item in movements
)
assert any(
    item["type"] == "RESTOCK" and item["reference"] == f"Отмена заказа №{order['id']}"
    for item in movements
)
print("API: регистрация, роли, избранное, отзывы, поставка, FEFO, заказ, отмена и цены — успешно")

status, _ = request("GET", "/api/v1/inventory/batches", token=customer_token)
assert status == 403
today = datetime.now(ZoneInfo("Europe/Moscow")).date()
for days in (-1, 0):
    status, receipt = request("POST", "/api/v1/deliveries", {
        "supplierId": 1, "deliveryNumber": f"BOUNDARY-{days}", "deliveredAt": (today - timedelta(days=2)).isoformat(),
        "items": [{"perfumeId": 3, "quantity": 3, "unitCost": 1000, "shelfLifeDays": 2 + days}]
    }, manager_token)
    assert status == 201
    status, batches = request("GET", "/api/v1/inventory/batches", token=manager_token)
    assert status == 200 and len(batches) == 675 + days
    batch = next(b for b in batches if b["batchId"] == receipt["items"][0]["batchId"])
    assert batch["daysUntilExpiration"] == days and batch["quantityAvailable"] == 3
    assert batch["deliveryNumber"] == f"BOUNDARY-{days}"
    status, inventory = request("GET", "/api/v1/inventory", token=manager_token)
    assert status == 200
    stock = next(row for row in inventory if row["perfumeId"] == 3)
    assert stock["totalAvailable"] == (12 if days < 0 else 15)
    status, hot = request("GET", "/api/v1/recommendations/hot", token=manager_token)
    assert status == 200 and hot[0]["perfumeId"] == 3
    assert hot[0]["priority"] == (32 if days < 0 else 115)
print("API: доступ к партиям, просрочка, последний день и приоритет предложений — успешно")
