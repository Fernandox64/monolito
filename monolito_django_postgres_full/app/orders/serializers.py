from decimal import Decimal

from django.db import transaction
from rest_framework import serializers
from .models import Order, OrderItem
from catalog.models import Product

class OrderItemReadSerializer(serializers.ModelSerializer):
    product_name = serializers.CharField(source="product.name", read_only=True)
    class Meta:
        model = OrderItem
        fields = ["id", "product", "product_name", "qty", "price"]

class OrderItemWriteSerializer(serializers.Serializer):
    product_id = serializers.IntegerField()
    qty = serializers.IntegerField(min_value=1)

    def validate_product_id(self, value):
        if not Product.objects.filter(id=value).exists():
            raise serializers.ValidationError("Produto inexistente")
        return value

class OrderReadSerializer(serializers.ModelSerializer):
    items = OrderItemReadSerializer(many=True, read_only=True)

    class Meta:
        model = Order
        fields = ["id", "user", "created_at", "status", "total", "items"]
        read_only_fields = fields


class OrderWriteSerializer(serializers.ModelSerializer):
    items = OrderItemWriteSerializer(many=True, write_only=True)

    class Meta:
        model = Order
        fields = ["id", "user", "items"]
        read_only_fields = ["id"]

    def validate_items(self, value):
        if not value:
            raise serializers.ValidationError("Informe ao menos um item no pedido.")
        return value

    def create(self, validated_data):
        items_data = validated_data.pop("items")
        product_ids = [item["product_id"] for item in items_data]
        products = Product.objects.in_bulk(product_ids)
        missing = sorted(set(product_ids) - set(products.keys()))
        if missing:
            raise serializers.ValidationError(
                {"items": f"Produtos inexistentes: {', '.join(str(x) for x in missing)}"}
            )

        total = Decimal("0")
        order_items = []

        with transaction.atomic():
            order = Order.objects.create(user=validated_data.get("user"))
            for item in items_data:
                product = products[item["product_id"]]
                qty = item["qty"]
                price = product.price
                total += price * qty
                order_items.append(
                    OrderItem(order=order, product=product, qty=qty, price=price)
                )

            OrderItem.objects.bulk_create(order_items)
            order.total = total
            order.save(update_fields=["total"])

        return order
