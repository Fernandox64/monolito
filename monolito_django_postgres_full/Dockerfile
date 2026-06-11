FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    DEBIAN_FRONTEND=noninteractive

WORKDIR /code

COPY requirements.txt /code/requirements.txt
RUN python -m pip install --upgrade pip && \
    pip install --no-cache-dir -r requirements.txt

COPY app /code/app
COPY docker/entrypoint.sh /code/docker/entrypoint.sh
RUN chmod +x /code/docker/entrypoint.sh

EXPOSE 8000
CMD ["/code/docker/entrypoint.sh"]
