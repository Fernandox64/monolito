from rest_framework import serializers
from .models import Product, Category

class CategorySerializer(serializers.ModelSerializer):
    class Meta:
        model = Category
        fields = ["id", "name"]

class ProductSerializer(serializers.ModelSerializer):
    category = CategorySerializer(read_only=True)
    category_name = serializers.CharField(write_only=True, required=False)

    class Meta:
        model = Product
        fields = ["id", "name", "sku", "price", "stock", "category", "category_name"]

    def create(self, validated_data):
        cat_name = validated_data.pop("category_name", None)
        if cat_name:
            from .models import Category
            category, _ = Category.objects.get_or_create(name=cat_name)
            validated_data["category"] = category
        return super().create(validated_data)
