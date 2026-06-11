-- wrk_mix.lua
-- Linux/WSL:
--   TARGET=micro MAX_PRODUCT_ID=10000 wrk -t4 -c40 -d60s -s wrk_mix.lua http://localhost:8080
--   TARGET=monolith MAX_PRODUCT_ID=10000 wrk -t4 -c40 -d60s -s wrk_mix.lua http://localhost:8000

math.randomseed(42)

local target = string.lower(os.getenv("TARGET") or "micro")
local max_pid = tonumber(os.getenv("MAX_PRODUCT_ID") or "10000")

local w_get_products = tonumber(os.getenv("W_GET_PRODUCTS") or "70")
local w_get_categories = tonumber(os.getenv("W_GET_CATEGORIES") or "15")
local w_get_orders = tonumber(os.getenv("W_GET_ORDERS") or "10")
local w_post_order = tonumber(os.getenv("W_POST_ORDER") or "5")
local sum = w_get_products + w_get_categories + w_get_orders + w_post_order

local function randint(a, b) return math.random(a, b) end

local function paths()
  if target == "micro" then
    return "/api/catalog/products?page=0&size=20",
           "/api/catalog/categories",
           "/api/orders?page=0&size=20",
           "/api/orders"
  end
  return "/api/products/?page=1&page_size=20",
         "/api/categories/",
         "/api/orders/?page=1&page_size=20",
         "/api/orders/"
end

local p_products, p_categories, p_orders_get, p_orders_post = paths()

request = function()
  local r = randint(1, sum)

  if r <= w_get_products then
    return wrk.format("GET", p_products)
  end
  if r <= (w_get_products + w_get_categories) then
    return wrk.format("GET", p_categories)
  end
  if r <= (w_get_products + w_get_categories + w_get_orders) then
    return wrk.format("GET", p_orders_get)
  end

  local nItems = randint(1, 3)
  local items = {}
  for i = 1, nItems do
    local pid = randint(1, math.max(1, max_pid))
    local qty = randint(1, 3)
    local price = randint(100, 500000)
    if target == "micro" then
      items[#items+1] = string.format([[{"productId":%d,"quantity":%d,"unitPriceCents":%d}]], pid, qty, price)
    else
      items[#items+1] = string.format([[{"product_id":%d,"quantity":%d,"unit_price_cents":%d}]], pid, qty, price)
    end
  end

  local body
  if target == "micro" then
    body = string.format([[{"customerName":"Customer","items":[%s]}]], table.concat(items, ","))
  else
    body = string.format([[{"customer_name":"Customer","items":[%s]}]], table.concat(items, ","))
  end

  return wrk.format("POST", p_orders_post, { ["Content-Type"] = "application/json" }, body)
end
