import http from 'k6/http';
import { check, sleep } from 'k6';
import { randomSeed, randomIntBetween } from 'k6';

// =====================
// Config (via env vars)
// =====================
// TARGET should be either "micro" or "monolith"
const TARGET = (__ENV.TARGET || 'micro').toLowerCase();

const BASE_URL = __ENV.BASE_URL || (TARGET === 'micro' ? 'http://localhost:8080' : 'http://localhost:8000');

// Endpoint mapping (override if needed)
const PATH_PRODUCTS   = __ENV.PATH_PRODUCTS   || (TARGET === 'micro' ? '/api/catalog/products' : '/api/products/');
const PATH_CATEGORIES = __ENV.PATH_CATEGORIES || (TARGET === 'micro' ? '/api/catalog/categories' : '/api/categories/');
const PATH_ORDERS     = __ENV.PATH_ORDERS     || (TARGET === 'micro' ? '/api/orders' : '/api/orders/');

// Pagination knobs
const PAGE_PARAM = __ENV.PAGE_PARAM || 'page';
const SIZE_PARAM = __ENV.SIZE_PARAM || (TARGET === 'micro' ? 'size' : 'page_size');
const PAGE_VALUE = __ENV.PAGE_VALUE || (TARGET === 'micro' ? '0' : '1');
const SIZE_VALUE = __ENV.SIZE_VALUE || '20';

// Product ID range for order creation (set this!)
const MAX_PRODUCT_ID = parseInt(__ENV.MAX_PRODUCT_ID || '10000', 10);

// Mix weights (relative)
const W_GET_PRODUCTS   = parseInt(__ENV.W_GET_PRODUCTS   || '70', 10);
const W_GET_CATEGORIES = parseInt(__ENV.W_GET_CATEGORIES || '15', 10);
const W_GET_ORDERS     = parseInt(__ENV.W_GET_ORDERS     || '10', 10);
const W_POST_ORDER     = parseInt(__ENV.W_POST_ORDER     || '5', 10);

export const options = {
  vus: parseInt(__ENV.VUS || '50', 10),
  duration: __ENV.DURATION || '60s',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<800'],
  },
};

randomSeed(42);

function urlWithPage(base, path) {
  const sep = path.includes('?') ? '&' : '?';
  return `${base}${path}${sep}${PAGE_PARAM}=${PAGE_VALUE}&${SIZE_PARAM}=${SIZE_VALUE}`;
}

function buildOrderPayload() {
  const nItems = randomIntBetween(1, 3);
  const items = [];
  for (let i = 0; i < nItems; i++) {
    const pid = randomIntBetween(1, Math.max(1, MAX_PRODUCT_ID));
    const qty = randomIntBetween(1, 3);
    const price = randomIntBetween(100, 500000); // cents
    if (TARGET === 'micro') {
      items.push({ productId: pid, quantity: qty, unitPriceCents: price });
    } else {
      items.push({ product_id: pid, quantity: qty, unit_price_cents: price });
    }
  }
  if (TARGET === 'micro') {
    return { customerName: `Customer ${__VU}-${__ITER}`, items };
  }
  return { customer_name: `Customer ${__VU}-${__ITER}`, items };
}

export default function () {
  const total = W_GET_PRODUCTS + W_GET_CATEGORIES + W_GET_ORDERS + W_POST_ORDER;
  const r = randomIntBetween(1, total);

  // 1) GET products
  if (r <= W_GET_PRODUCTS) {
    const res = http.get(urlWithPage(BASE_URL, PATH_PRODUCTS));
    check(res, { 'GET products: 200': (x) => x.status === 200 });
    sleep(0.2);
    return;
  }

  // 2) GET categories
  if (r <= W_GET_PRODUCTS + W_GET_CATEGORIES) {
    const res = http.get(`${BASE_URL}${PATH_CATEGORIES}`);
    check(res, { 'GET categories: 200': (x) => x.status === 200 });
    sleep(0.2);
    return;
  }

  // 3) GET orders
  if (r <= W_GET_PRODUCTS + W_GET_CATEGORIES + W_GET_ORDERS) {
    const res = http.get(urlWithPage(BASE_URL, PATH_ORDERS));
    check(res, { 'GET orders: 200': (x) => x.status === 200 });
    sleep(0.2);
    return;
  }

  // 4) POST order
  const payload = buildOrderPayload();
  const res = http.post(`${BASE_URL}${PATH_ORDERS}`, JSON.stringify(payload), {
    headers: { 'Content-Type': 'application/json' },
  });

  check(res, { 'POST order: 200/201': (x) => x.status === 200 || x.status === 201 });
  sleep(0.2);
}
