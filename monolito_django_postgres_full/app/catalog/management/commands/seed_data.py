import random
from django.core.management.base import BaseCommand
from faker import Faker
from catalog.models import Category, Product
from orders.models import Order, OrderItem

class Command(BaseCommand):
    help = "Popula o banco com dados de teste. Padrão: 10.000 produtos e 100 categorias."

    def add_arguments(self, parser):
        parser.add_argument("--products", type=int, default=10000, help="Quantidade de produtos (default: 10000)")
        parser.add_argument("--categories", type=int, default=100, help="Quantidade de categorias (default: 100)")
        parser.add_argument("--orders", type=int, default=0, help="Quantidade de pedidos (default: 0)")
        parser.add_argument("--min-items", type=int, default=1, help="Itens mínimos por pedido (default: 1)")
        parser.add_argument("--max-items", type=int, default=3, help="Itens máximos por pedido (default: 3)")

    def handle(self, *args, **opts):
        fake = Faker("pt_BR")
        n_categories = opts["categories"]
        n_products = opts["products"]
        n_orders = opts["orders"]
        min_items = max(1, opts["min_items"])
        max_items = max(min_items, opts["max_items"])

        self.stdout.write(self.style.NOTICE(f"Criando {n_categories} categorias..."))
        categories = [Category(name=fake.unique.word().capitalize()) for _ in range(n_categories)]
        Category.objects.bulk_create(categories, ignore_conflicts=True)
        categories = list(Category.objects.all()) or [Category.objects.create(name="Geral")]

        self.stdout.write(self.style.NOTICE(f"Criando {n_products} produtos... (lotes de 1000)"))
        batch, created = [], 0
        for i in range(1, n_products + 1):
            cat = random.choice(categories)
            price = round(random.uniform(10, 1000), 2)
            batch.append(Product(
                name=fake.unique.sentence(nb_words=3)[:200],
                sku=f"SKU-{i:06d}",
                price=price,
                stock=random.randint(0, 500),
                category=cat,
            ))
            if len(batch) >= 1000:
                Product.objects.bulk_create(batch, ignore_conflicts=True)
                created += len(batch)
                batch.clear()
                self.stdout.write(self.style.SUCCESS(f"  -> {created}/{n_products}"))
        if batch:
            Product.objects.bulk_create(batch, ignore_conflicts=True)
            created += len(batch)
            self.stdout.write(self.style.SUCCESS(f"  -> {created}/{n_products}"))
        self.stdout.write(self.style.SUCCESS(f"Total de produtos: {Product.objects.count()}"))

        if n_orders > 0:
            self.stdout.write(self.style.NOTICE(f"Criando {n_orders} pedidos..."))
            product_ids = list(Product.objects.values_list("id", flat=True))
            orders_to_create = [Order(status="CREATED", total=0) for _ in range(n_orders)]
            Order.objects.bulk_create(orders_to_create, batch_size=1000)
            orders = list(Order.objects.order_by("-id")[:n_orders][::-1])
            items_batch = []
            for order in orders:
                n_items = random.randint(min_items, max_items)
                chosen = random.choices(product_ids, k=n_items)
                total = 0
                for pid in chosen:
                    from catalog.models import Product as P
                    p = P.objects.only("id", "price").get(id=pid)
                    qty = random.randint(1, 3)
                    items_batch.append(OrderItem(order=order, product_id=pid, qty=qty, price=p.price))
                    total += p.price * qty
                order.total = total
            OrderItem.objects.bulk_create(items_batch, batch_size=2000)
            Order.objects.bulk_update(orders, ["total"], batch_size=1000)
            self.stdout.write(self.style.SUCCESS(f"Pedidos criados: {len(orders)}; Itens: {len(items_batch)}"))
