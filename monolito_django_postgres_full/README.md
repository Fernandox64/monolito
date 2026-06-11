# Monólito Django — PostgreSQL (API + Páginas Bootstrap + Seed)

## Como rodar (Docker — recomendado)

```bash
cd monolito_django_postgres_full
cp .env.example .env
docker compose build --no-cache web
docker compose up
```

- UI: `/products/`, `/categories/`, `/orders/`
- API: `/api/`
- Raiz `/` retorna links em JSON

Criar superusuário (opcional):
```bash
docker compose exec web python app/manage.py createsuperuser
```

Popular 10.000 produtos + 100 categorias:
```bash
docker compose exec web python app/manage.py seed_data
```
Criar também pedidos (ex.: 2.000 pedidos com 1–3 itens):
```bash
docker compose exec web python app/manage.py seed_data --orders 2000 --min-items 1 --max-items 3
```

## Rodar local (sem Docker)

1) Criar DB/usuário no Postgres:
```sql
CREATE DATABASE appdb;
CREATE USER app WITH ENCRYPTED PASSWORD 'app';
GRANT ALL PRIVILEGES ON DATABASE appdb TO app;
```

2) Variáveis de ambiente:
```bash
export SECRET_KEY=dev-not-safe
export POSTGRES_DB=appdb
export POSTGRES_USER=app
export POSTGRES_PASSWORD=app
export POSTGRES_HOST=127.0.0.1
export POSTGRES_PORT=5432
```

3) Instalar & rodar:
```bash
python -m venv .venv
source .venv/bin/activate   # Windows: .venv\Scripts\activate
pip install --upgrade pip
pip install -r requirements.txt
python app/manage.py migrate
python app/manage.py runserver
```

4) Seed:
```bash
python app/manage.py seed_data
```

Veja também `docs/erd.txt` com um resumo simples do esquema (PNG não incluído).
