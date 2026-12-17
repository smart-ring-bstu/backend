# AURING — Backend

Бэкенд-сервис проекта AURING (учебный проект БГТУ).

**Стек:** Java 21, Spring Boot, Maven, MySQL 8.4, Flyway, Docker.

## Локальный запуск

### 1. Откройте проект

Установите [IntelliJ IDEA](https://www.jetbrains.com/idea/download) и [Docker Desktop](https://www.docker.com/products/docker-desktop/). Если репозиторий ещё не скачан, выполните:

```bash
git clone https://github.com/smart-ring-bstu/backend.git
cd backend
```

В IDEA выберите **File → Open** и откройте папку `backend`. В **File → Project Structure → Project → SDK** выберите JDK 21. Если его нет в списке, используйте **Add SDK → Download JDK**.

### 2. Запустите MySQL

Создайте файл `.env` рядом с `compose.yaml` и задайте пароли для локальной базы:

```dotenv
MYSQL_PASSWORD=your_local_password
MYSQL_ROOT_PASSWORD=your_local_root_password
```

Подставьте свои значения. Файл `.env` с паролями храните локально.

Из корня репозитория запустите:

```bash
docker compose up -d mysql
docker compose ps
docker compose logs -f mysql
```

Дождитесь сообщения `ready for connections` для порта `3306` в журнале MySQL. Нажмите Ctrl+C, чтобы выйти из просмотра журнала. Spring на компьютере подключается через порт `3307`. Данные сохраняются в томе Docker между перезапусками. MySQL создаёт базу и пользователя по переменным Compose при первой инициализации тома.

### 3. Запустите Spring Boot

Откройте **Run → Edit Configurations → SmartRingApplication** и добавьте в **Environment variables**:

| Переменная | Значение |
|---|---|
| `DB_URL` | `jdbc:mysql://127.0.0.1:3307/auring_web` |
| `DB_USER` | `auring` |
| `DB_PASSWORD` | Значение `MYSQL_PASSWORD` из `.env` |

Запустите класс `SmartRingApplication` зелёным треугольником. Flyway применит миграции из `src/main/resources/db/migration` при старте. Первая миграция создаёт таблицы `ring_variants` и `rings`. Об успешном запуске сообщает строка `Started SmartRingApplication`.

### 4. Проверьте API

| Запрос | Ожидаемый результат |
|---|---|
| [GET /actuator/health](http://localhost:8080/actuator/health) | В ответе есть `"status":"UP"`. |
| [GET /api/v1/catalog](http://localhost:8080/api/v1/catalog) | Список вариантов колец с ценой `price` и количеством доступных экземпляров `availableQuantity`. На свежей базе список пустой (`[]`). |

После применения миграции V3 загрузите демонстрационные экземпляры в локальный склад. По запросу `mysql` введите `MYSQL_PASSWORD` из `.env`.

```bash
docker compose cp scripts/seed-local-stock.sql mysql:/tmp/seed-local-stock.sql
docker compose exec mysql mysql -u auring -p auring_web -e "source /tmp/seed-local-stock.sql"
```

Скрипт добавляет по два экземпляра для размеров 6–12 в каждом из четырёх цветов. При повторном запуске сохраняются цены существующих вариантов и текущий статус каждого экземпляра.

[Контракт корзины и заказов с примерами JSON](docs/cart-orders-api.md).

## Доступ к управлению блогом

Чтение блога доступно всем посетителям. Публиковать, редактировать и удалять
статьи могут только аккаунты с ролью `DEVELOPER`.
Миграция `V5__add_web_user_roles.sql` присваивает роль `USER` существующим
аккаунтам. Новые аккаунты также получают `USER` при регистрации.

Чтобы выдать доступ, администратор базы данных выполняет запрос для уже
зарегистрированного аккаунта разработчика, подставив его адрес:

```sql
UPDATE users
SET account_role = 'DEVELOPER'
WHERE email = 'developer@example.com';
```

Для отзыва доступа присвойте тому же аккаунту роль `USER`.
Сервер проверяет роль при каждом изменении статьи.
После смены роли обновите страницу сайта, чтобы меню отобразило новые права.

## Проверка кода перед pull request

Запустите локальную MySQL и задайте те же три переменные в терминале, из которого запускаете Maven. Переменные конфигурации запуска IDEA действуют при запуске приложения из этой конфигурации.

Пример для PowerShell:

```powershell
$env:DB_URL = "jdbc:mysql://127.0.0.1:3307/auring_web"
$env:DB_USER = "auring"
$env:DB_PASSWORD = "your_local_password"
.\mvnw.cmd verify
```

На Linux и macOS задайте переменные с помощью `export` и выполните `./mvnw verify`. Проверка запускает тесты и анализ PMD по правилам из [config/pmd.xml](config/pmd.xml).

В pull request в `develop` и `main` проверка **build** запускает `./mvnw -B verify` с отдельной тестовой MySQL. Замечания PMD отображаются как предупреждения в **Checks** и у изменённых строк в **Files changed**.

## Запуск бэкенда в Docker

Из корня репозитория соберите образ:

```bash
docker build -t backend:local .
```

При запуске контейнера задайте `DB_URL`, `DB_USER` и `DB_PASSWORD` и подключите его к сети, из которой доступна MySQL. Если оба контейнера подключены к сети из `compose.yaml`, JDBC-адрес будет `jdbc:mysql://mysql:3306/auring_web`.

Пример для PowerShell. Сначала запустите MySQL и дождитесь её готовности по шагу 2. Если приложение уже запущено в IDEA, остановите его, чтобы освободить порт `8080`.

```powershell
$mysqlContainer = docker compose ps -q mysql
$mysqlNetwork = docker inspect --format '{{range $name, $network := .NetworkSettings.Networks}}{{$name}}{{end}}' $mysqlContainer
$env:DB_PASSWORD = "your_local_password"
docker run --rm --network $mysqlNetwork -p 127.0.0.1:8080:8080 -e DB_URL=jdbc:mysql://mysql:3306/auring_web -e DB_USER=auring -e DB_PASSWORD backend:local
```

Вместо `your_local_password` укажите значение `MYSQL_PASSWORD` из `.env`. После запуска проверьте те же адреса API на `localhost:8080`.

## Обратная связь и ограничение входа

Форма «О компании» отправляет обращение через `POST /api/v1/feedback` с CSRF-токеном. Ответ `201` означает, что обращение сохранено в MySQL. Войдя с ролью `DEVELOPER`, откройте `/api/v1/feedback` на том же сайте. API возвращает до 50 обращений от новых к старым. Для следующей страницы передайте `?before=<id последнего обращения>`.

После пяти неудачных попыток входа для пары «нормализованный email и IP» сервер возвращает `429` с `Retry-After` в секундах до истечения 15 минут. Счётчики хранятся в памяти процесса. По умолчанию учитывается адрес TCP-соединения.

Если API стоит за доверенным nginx, который перезаписывает `X-Forwarded-For`, задайте бэкенду `--server.forward-headers-strategy=native` и `--server.tomcat.remoteip.internal-proxies=<регулярное выражение для точных адресов прокси>`. Доступ к API на стенде должен идти через этот nginx.
