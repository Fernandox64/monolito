from decimal import Decimal

from django.contrib.auth import get_user_model
from rest_framework.test import APITestCase

from catalog.models import Category, Product
from .models import Order


class OrderApiTests(APITestCase):
    def setUp(self):
        self.user = get_user_model().objects.create_user(
            username="tester",
            email="tester@example.com",
            password="password123",
        )
        category = Category.objects.create(name="Utilidades")
        self.product_a = Product.objects.create(
            name="Produto A",
            sku="SKU-000101",
            price=Decimal("10.00"),
            stock=50,
            category=category,
        )
        self.product_b = Product.objects.create(
            name="Produto B",
            sku="SKU-000102",
            price=Decimal("15.00"),
            stock=60,
            category=category,
        )

    def test_create_order_persists_items_and_total(self):
        payload = {
            "user": self.user.id,
            "items": [
                {"product_id": self.product_a.id, "qty": 2},
                {"product_id": self.product_b.id, "qty": 1},
            ],
        }

        response = self.client.post("/api/orders/", payload, format="json")

        self.assertEqual(response.status_code, 201)
        self.assertEqual(Order.objects.count(), 1)
        order = Order.objects.first()
        self.assertEqual(order.items.count(), 2)
        self.assertEqual(order.total, Decimal("35.00"))
        self.assertEqual(Decimal(response.data["total"]), Decimal("35.00"))

    def test_create_order_rejects_empty_items(self):
        payload = {"user": self.user.id, "items": []}

        response = self.client.post("/api/orders/", payload, format="json")

        self.assertEqual(response.status_code, 400)
        self.assertIn("items", response.data)
