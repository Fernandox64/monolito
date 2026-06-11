#!/usr/bin/env bash
set -e

echo "Aguardando PostgreSQL em ${POSTGRES_HOST}:${POSTGRES_PORT} ..."
python - <<'PY'
import os, time
import psycopg2
host = os.getenv('POSTGRES_HOST','db')
port = int(os.getenv('POSTGRES_PORT','5432'))
user = os.getenv('POSTGRES_USER','app')
pwd  = os.getenv('POSTGRES_PASSWORD','app')
db   = os.getenv('POSTGRES_DB','appdb')
for i in range(120):
    try:
        conn = psycopg2.connect(host=host, port=port, user=user, password=pwd, dbname=db)
        conn.close()
        print("Postgres pronto!")
        break
    except Exception as e:
        print("Postgres indisponível, tentando novamente...", e)
        time.sleep(2)
else:
    raise SystemExit("ERRO: Postgres não ficou pronto a tempo.")
PY

echo "Aplicando migrações..."
python /code/app/manage.py makemigrations --noinput
python /code/app/manage.py migrate --noinput

echo "Iniciando servidor Django..."
exec python /code/app/manage.py runserver 0.0.0.0:8000
