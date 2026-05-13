# Hackaton Technockratos

Проект состоит из нескольких частей:

- `core` - backend админ-платформы miniapp на Spring Boot.
- `frontend` - frontend админ-платформы на React/Vite.
- `miniapp-sdk` - Java SDK для интеграции miniapp.
- `kemaless-bank` - backend банка на Spring Boot.
- `kemaless-bank/frontend` - frontend банка на React/Vite.
- `payment-miniapp` - backend платежного miniapp.
- `docker-compose.yml` - PostgreSQL с pgvector, MinIO и backend админ-платформы.

## Требования

Перед запуском установите:

- Java 21
- Docker Desktop или Docker Engine с Docker Compose
- Node.js 20+
- npm или pnpm
- Git

На Windows команды Maven лучше запускать через `mvnw.cmd`. На Linux/macOS/Git Bash можно использовать `./mvnw`.

## Быстрый запуск админ-платформы

### 1. Склонируйте проект

```bash
git clone https://github.com/kemalthes/miniapp-platfrom.git
cd hackaton-technockratos
```

### 2. Создайте `.env`

Bash:

```bash
cp .env.sample .env
```

По умолчанию важные значения уже заполнены:

```env
SERVER_PORT=8082
POSTGRES_PORT=15432
POSTGRES_DATABASE=platform_db
POSTGRES_USERNAME=postgres
POSTGRES_PASSWORD=postgres
PLATFORM_ADMIN_USERNAME=admin
PLATFORM_ADMIN_PASSWORD=strong-password
```

AI по умолчанию выключен:

```env
PLATFORM_AI_COPILOT_ENABLED=false
```

Если хотите включить AI, заполните ключ и включите флаг:

```env
PLATFORM_AI_COPILOT_ENABLED=true
SPRING_AI_OPENAI_SDK_API_KEY=<ваш_api_key>
SPRING_AI_OPENAI_SDK_BASE_URL=<base_url_если_нужен>
SPRING_AI_OPENAI_SDK_CHAT_MODEL=gpt-4o-mini
```

### 3. Соберите backend админ-платформы

Bash:

```bash
cd core
./mvnw clean package -DskipTests
cd ..
```

### 4. Запустите backend, PostgreSQL и MinIO

```bash
docker compose up --build -d
```

Логин и пароль MinIO берутся из `.env`:

```env
PLATFORM_AI_MEDIA_MINIO_ACCESS_KEY=minioadmin
PLATFORM_AI_MEDIA_MINIO_SECRET_KEY=minioadmin
```

### 5. Запустите frontend админ-платформы

В отдельном терминале:

```bash
cd frontend
npm install
npm run dev
```

Frontend откроется по адресу:

```text
http://localhost:5173
```

Если нужен другой порт:

```bash
npm run dev -- --port 5174
```

Данные для входа в админку:

```text
login: admin
password: strong-password
```

## Запуск банка

Банк использует `miniapp-sdk`, поэтому сначала установите SDK в локальный Maven-репозиторий.

Bash:

```bash
cd miniapp-sdk
./mvnw clean install -DskipTests
cd ..
```
Для банка нужна база данных. Можно использовать PostgreSQL из `docker-compose.yml`.

Создайте отдельную базу:

```bash
docker compose exec postgres psql -U postgres -d platform_db -c "CREATE DATABASE kemaless_bank_db;"
```

В `.env` укажите подключение банка к этой базе:

```env
BANK_SERVER_PORT=8080
BANK_SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:15432/kemaless_bank_db
BANK_SPRING_DATASOURCE_USERNAME=postgres
BANK_SPRING_DATASOURCE_PASSWORD=postgres
BANK_JWT_SECRET=jwt-secret-example
BANK_PUBLIC_UI_URL=http://localhost:5174
```

Запустите backend банка:

PowerShell:

```powershell
cd kemaless-bank
.\mvnw.cmd spring-boot:run
```

Bash:

```bash
cd kemaless-bank
./mvnw spring-boot:run
```

Backend банка будет доступен по адресу:

```text
http://localhost:8080
```

### Frontend банка

В отдельном терминале:

```bash
cd kemaless-bank/frontend
pnpm install
pnpm dev -- --port 5174
```

Frontend банка:

```text
http://localhost:5174
```

## Запуск payment-miniapp

`payment-miniapp` запускается отдельным Spring Boot приложением.

Проверьте `.env`:

```env
PAYMENT_MINIAPP_SERVER_PORT=8091
MINIAPP_CODE=miniapp-code-example
PLATFORM_BASE_URL=http://localhost:8082
MINIAPP_HOST_API_BASE_URL=http://localhost:8080
```

Запуск:

PowerShell:

```powershell
cd payment-miniapp
.\mvnw.cmd spring-boot:run
```

Bash:

```bash
cd payment-miniapp
./mvnw spring-boot:run
```

Payment miniapp будет доступен по адресу:

```text
http://localhost:8091
```

## Полный локальный сценарий

Для демонстрации всей связки поднимите сервисы в таком порядке:

1. PostgreSQL, MinIO и `core`:

```bash
docker compose up --build -d
```

2. Frontend админ-платформы:

```bash
cd frontend
npm run dev
```

3. Backend банка:

```bash
cd kemaless-bank
./mvnw spring-boot:run
```

4. Frontend банка:

```bash
cd kemaless-bank/frontend
pnpm dev -- --port 5174
```

5. Payment miniapp:

```bash
cd payment-miniapp
./mvnw spring-boot:run
```
