from rest_framework import viewsets
from rest_framework.response import Response
from rest_framework import status

from .models import Order
from .serializers import OrderReadSerializer, OrderWriteSerializer

class OrderViewSet(viewsets.ModelViewSet):
    queryset = (
        Order.objects.select_related("user")
        .prefetch_related("items__product")
        .all()
        .order_by("-id")
    )
    serializer_class = OrderReadSerializer

    def get_serializer_class(self):
        if self.action in {"create", "update", "partial_update"}:
            return OrderWriteSerializer
        return OrderReadSerializer

    def create(self, request, *args, **kwargs):
        serializer = self.get_serializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        order = serializer.save()
        read_serializer = OrderReadSerializer(order, context=self.get_serializer_context())
        headers = self.get_success_headers(read_serializer.data)
        return Response(read_serializer.data, status=status.HTTP_201_CREATED, headers=headers)
