import http from 'k6/http';
import { check, sleep } from 'k6';

// TARGET: "micro" ou "monolith"
const TARGET = (__ENV.TARGET || 'micro').toLowerCase();
const BASE_URL = (__ENV.BASE_URL || (TARGET === 'micro' ? 'http://localhost:9000' : 'http://localhost:8000')).replace(/\/+$/, '');

// Endpoints (ajuste se necessário)
const PATH_PRODUCTS   = __ENV.PATH_PRODUCTS   || (TARGET === 'micro' ? '/api/products'   : '/api/products/');
const PATH_CATEGORIES = __ENV.PATH_CATEGORIES || (TARGET === 'micro' ? '/api/categories' : '/api/categories/');
// no micro, o gateway expõe /api/orders
const PATH_ORDERS     = __ENV.PATH_ORDERS     || (TARGET === 'micro' ? '/api/orders'             : '/api/orders/');

// Paginação
const PAGE_PARAM = __ENV.PAGE_PARAM || 'page';
const SIZE_PARAM = __ENV.SIZE_PARAM || (TARGET === 'micro' ? 'size' : 'page_size');
const PAGE_VALUE = __ENV.PAGE_VALUE || (TARGET === 'micro' ? '0' : '1');
const SIZE_VALUE = __ENV.SIZE_VALUE || '20';

// Range para criação de pedidos
const MAX_PRODUCT_ID = parseInt(__ENV.MAX_PRODUCT_ID || '10000', 10);

// Pesos do mix
const W_GET_PRODUCTS   = parseInt(__ENV.W_GET_PRODUCTS   || '70', 10);
const W_GET_CATEGORIES = parseInt(__ENV.W_GET_CATEGORIES || '15', 10);
const W_GET_ORDERS     = parseInt(__ENV.W_GET_ORDERS     || '10', 10);
const W_POST_ORDER     = parseInt(__ENV.W_POST_ORDER     || '5', 10);

export const options = {
  vus: parseInt(__ENV.VUS || '1', 10),
  duration: __ENV.DURATION || '5s',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<800'],
  },
};

function randInt(min, max) {
  return Math.floor(Math.random() * (max - min + 1)) + min;
}

function urlWithPage(path) {
  const sep = path.includes('?') ? '&' : '?';
  return `${BASE_URL}${path}${sep}${PAGE_PARAM}=${PAGE_VALUE}&${SIZE_PARAM}=${SIZE_VALUE}`;
}

function buildOrderPayload() {
  const nItems = randInt(1, 3);
  const items = [];
  for (let i = 0; i < nItems; i++) {
    const pid = randInt(1, Math.max(1, MAX_PRODUCT_ID));
    const qty = randInt(1, 3);
    if (TARGET === 'micro') {
      const price = randInt(100, 500000); // cents
      items.push({ productId: pid, quantity: qty, unitPriceCents: price });
    } else {
      items.push({ product_id: pid, qty });
    }
  }
  if (TARGET === 'micro') return { customerName: `Customer`, items };
  return { items };
}

export default function () {
  const total = W_GET_PRODUCTS + W_GET_CATEGORIES + W_GET_ORDERS + W_POST_ORDER;
  const r = randInt(1, total);

  if (r <= W_GET_PRODUCTS) {
    const res = http.get(urlWithPage(PATH_PRODUCTS), { tags: { endpoint: 'products', target: TARGET } });
    check(res, { 'GET products 200': (x) => x.status === 200 });
    sleep(0.2);
    return;
  }

  if (r <= W_GET_PRODUCTS + W_GET_CATEGORIES) {
    const res = http.get(`${BASE_URL}${PATH_CATEGORIES}`, { tags: { endpoint: 'categories', target: TARGET } });
    check(res, { 'GET categories 200': (x) => x.status === 200 });
    sleep(0.2);
    return;
  }

  if (r <= W_GET_PRODUCTS + W_GET_CATEGORIES + W_GET_ORDERS) {
    const res = http.get(urlWithPage(PATH_ORDERS), { tags: { endpoint: 'orders', target: TARGET } });
    check(res, { 'GET orders 200': (x) => x.status === 200 });
    sleep(0.2);
    return;
  }

  const payload = buildOrderPayload();
  const res = http.post(`${BASE_URL}${PATH_ORDERS}`, JSON.stringify(payload), {
    headers: { 'Content-Type': 'application/json' },
    tags: { endpoint: 'orders_post', target: TARGET },
  });
  check(res, {
    'POST order expected status': (x) =>
      TARGET === 'micro' ? x.status === 202 : (x.status === 200 || x.status === 201)
  });
  sleep(0.2);
}
