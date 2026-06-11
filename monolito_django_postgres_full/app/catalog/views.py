from django.core.paginator import Paginator
from django.shortcuts import render
from django.db.models import Q
from .models import Product, Category

def products_page(request):
    q = request.GET.get("q", "").strip()
    qs = Product.objects.select_related("category").all().order_by("id")
    if q:
        qs = qs.filter(Q(name__icontains=q) | Q(sku__icontains=q))
    paginator = Paginator(qs, 50)
    page_obj = paginator.get_page(request.GET.get("page"))
    return render(request, "catalog/product_list.html", {"page_obj": page_obj})

def categories_page(request):
    q = request.GET.get("q", "").strip()
    qs = Category.objects.all().order_by("id")
    if q:
        qs = qs.filter(name__icontains=q)
    paginator = Paginator(qs, 50)
    page_obj = paginator.get_page(request.GET.get("page"))
    return render(request, "catalog/category_list.html", {"page_obj": page_obj})
