from django.contrib import admin
from django.urls import path, include, reverse
from rest_framework.routers import DefaultRouter
from catalog.api import ProductViewSet, CategoryViewSet
from orders.api import OrderViewSet
from django.http import JsonResponse
from catalog.views import products_page, categories_page
from orders.views import orders_page
from app.results_views import results_page, results_api

router = DefaultRouter()
router.register(r"products", ProductViewSet, basename="product")
router.register(r"categories", CategoryViewSet, basename="category")
router.register(r"orders", OrderViewSet, basename="order")

def root_links(request):
    data = {
        "products":   request.build_absolute_uri(reverse("product-list")),
        "categories": request.build_absolute_uri(reverse("category-list")),
        "orders":     request.build_absolute_uri(reverse("order-list")),
        "ui": {
            "products_page": request.build_absolute_uri("/products/"),
            "categories_page": request.build_absolute_uri("/categories/"),
            "orders_page": request.build_absolute_uri("/orders/"),
            "results_page": request.build_absolute_uri("/results/"),
        }
    }
    return JsonResponse(data)

urlpatterns = [
    path("", root_links),
    path("products/", products_page, name="products_page"),
    path("categories/", categories_page, name="categories_page"),
    path("orders/", orders_page, name="orders_page"),
    path("results/", results_page, name="results_page"),
    path("admin/", admin.site.urls),
    path("api/", include(router.urls)),
    path("api/results/", results_api, name="results_api"),
]
