from django.core.paginator import Paginator
from django.shortcuts import render
from .models import Order

def orders_page(request):
    q = request.GET.get("q", "").strip()
    qs = Order.objects.prefetch_related("items").all().order_by("-id")
    if q:
        qs = qs.filter(status__icontains=q)
    paginator = Paginator(qs, 50)
    page_obj = paginator.get_page(request.GET.get("page"))
    return render(request, "orders/order_list.html", {"page_obj": page_obj})
