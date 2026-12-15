# API корзины и заказов AURING

Денежные поля содержат числа в рублях. `size` приходит строкой, как в существующем каталоге. Цвета демонстрационного склада соответствуют идентификаторам страницы товара `brand`, `rose`, `mint`, `sand`.

Каталог доступен гостям. Для корзины и заказов используйте cookie сессии, полученную при входе или регистрации. Для `PUT`, `DELETE` и `POST` после входа запросите `GET /api/auth/csrf` с той же cookie и отправьте полученный `token` в заголовке из `headerName`. Для запросов с JSON укажите `Content-Type: application/json`.

## `GET /api/v1/catalog`

Ответ `200 OK`. `id` — идентификатор варианта кольца, который используется в URL позиции корзины.

```json
[
  {
    "id": 17,
    "model": "AURING",
    "color": "brand",
    "size": "8",
    "availableQuantity": 2,
    "price": 19900.00
  }
]
```

## Корзина

`GET /api/v1/cart` возвращает текущую корзину с ценами каталога. Пустая корзина возвращается как `{"items": [], "total": 0}`.

`PUT /api/v1/cart/items/17` создаёт позицию или заменяет её количество. Тело запроса содержит положительное целое число.

```json
{"quantity": 1}
```

И `GET`, и успешный `PUT` возвращают `200 OK` и корзину целиком.

```json
{
  "items": [
    {
      "variantId": 17,
      "model": "AURING",
      "color": "brand",
      "size": "8",
      "quantity": 1,
      "availableQuantity": 2,
      "unitPrice": 19900.00,
      "lineTotal": 19900.00
    }
  ],
  "total": 19900.00
}
```

`DELETE /api/v1/cart/items/17` удаляет позицию и возвращает `204 No Content`. Повторный `DELETE` также возвращает `204`.

## `POST /api/v1/orders`

Запрос содержит контакты получателя и адрес доставки. `entrance`, `apartment` и `office` можно опустить. Сервер берёт позиции из корзины текущего покупателя, рассчитывает сумму и фиксирует цены на момент оформления.

```json
{
  "contact": {
    "name": "Анна Иванова",
    "phone": "+375291234567",
    "email": "anna@example.com"
  },
  "deliveryAddress": {
    "city": "Минск",
    "street": "ул. Свердлова",
    "building": "13",
    "entrance": "1",
    "apartment": "42"
  }
}
```

Ответ `201 Created`. Каждая позиция соответствует одному физическому экземпляру. `createdAt` указан в UTC. После оформления корзина пуста, а выбранные экземпляры вычтены из `availableQuantity`.

```json
{
  "id": 51,
  "status": "PLACED",
  "createdAt": "2026-12-15T10:30:00Z",
  "total": 19900.00,
  "contact": {
    "name": "Анна Иванова",
    "phone": "+375291234567",
    "email": "anna@example.com"
  },
  "deliveryAddress": {
    "city": "Минск",
    "street": "ул. Свердлова",
    "building": "13",
    "entrance": "1",
    "apartment": "42",
    "office": null
  },
  "items": [
    {
      "ringId": 73,
      "variantId": 17,
      "model": "AURING",
      "color": "brand",
      "size": "8",
      "unitPrice": 19900.00
    }
  ]
}
```

Товар в корзине остаётся доступен другим покупателям до оформления заказа. Если остатка не хватает, `PUT` и `POST` возвращают `409 Conflict` с `Content-Type: application/problem+json`. Фронтенд может показать `detail` и предложить уменьшить количество. При таком ответе на оформление заказ, склад и корзина сохраняют прежнее состояние.

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Недостаточно колец выбранного варианта на складе.",
  "instance": "/api/v1/orders",
  "code": "INSUFFICIENT_STOCK",
  "variantId": 17,
  "requestedQuantity": 1,
  "availableQuantity": 0
}
```

Пустая корзина при оформлении возвращает `409` с кодом `CART_EMPTY`. Неизвестный вариант при добавлении возвращает `404` с кодом `VARIANT_NOT_FOUND`. Ошибки проверки полей возвращают `400`.

## `GET /api/v1/orders/me`

Ответ `200 OK` содержит заказы текущего покупателя, начиная с последнего. Для новых покупателей возвращается `[]`.

```json
[
  {
    "id": 51,
    "status": "PLACED",
    "createdAt": "2026-12-15T10:30:00Z",
    "total": 19900.00,
    "contact": {"name": "Анна Иванова", "phone": "+375291234567", "email": "anna@example.com"},
    "deliveryAddress": {
      "city": "Минск", "street": "ул. Свердлова", "building": "13",
      "entrance": "1", "apartment": "42", "office": null
    },
    "items": [
      {"ringId": 73, "variantId": 17, "model": "AURING", "color": "brand", "size": "8", "unitPrice": 19900.00}
    ]
  }
]
```
