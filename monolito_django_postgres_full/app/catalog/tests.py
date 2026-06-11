from decimal import Decimal

from rest_framework.test import APITestCase

from .models import Category, Product


class ProductApiTests(APITestCase):
    def setUp(self):
        category = Category.objects.create(name="Eletronicos")
        for i in range(1, 26):
            Product.objects.create(
                name=f"Produto {i}",
                sku=f"SKU-{i:06d}",
                price=Decimal("10.00"),
                stock=100,
                category=category,
            )

    def test_products_list_is_paginated(self):
        response = self.client.get("/api/products/")

        self.assertEqual(response.status_code, 200)
        self.assertIn("results", response.data)
        self.assertIn("count", response.data)
        self.assertEqual(response.data["count"], 25)
        self.assertEqual(len(response.data["results"]), 20)

    def test_products_include_embedded_category(self):
        response = self.client.get("/api/products/")

        self.assertEqual(response.status_code, 200)
        first = response.data["results"][0]
        self.assertIn("category", first)
        self.assertEqual(first["category"]["name"], "Eletronicos")
