ТЗ

Технологическая платформа для miniapp/webview
Проблема: Отсутствует универсальная и масштабируемая платформа, которая
позволяет централизованно управлять каталогом мини-приложений (miniapp),
предоставлять к ним прозрачный доступ через административную панель, а также
легко и безопасно встраивать их во внешние приложения (мобильные и веб) с
обеспечением бесшовной (single sign-on) авторизации пользователей.

В текущей архитектуре:
● Нет единого места для хранения и публикации миниаппов;
● Сложно централизованно управлять доступами, ролями и настройками
миниаппов для разных пользователей и групп;
● Отсутствует возможность мгновенного подключения миниаппов к внешним
приложениям без сложной ручной интеграции;
● Нет механизма бесшовной авторизации — пользователи сталкиваются с
повторным вводом логина/пароля при каждом переходе между сервисами, что
ухудшает пользовательский опыт и снижает безопасность;
● Внешние приложения требуют доработки под каждый новый миниапп, что
затрудняет расширение экосистемы и увеличивает стоимость поддержки;
● Отсутствует эффективная система мониторинга, сбора статистики и аудита
действий пользователей/администраторов.
Критерии приемки:
● Управление и админка — насколько удобно добавлять, публиковать, удалять
миниаппы, управлять ролями и правами, видеть статусы и статистику.
● Встраиваемость — насколько просто интегрировать миниапп в стороннее
приложение (единый стандарт), корректно ли работает передача контекста и
обмен данными с хостом.
● Бесшовная авторизация (SSO) — автоматический вход в миниапп без
повторного логина, завершение сессии при выходе из хоста, безопасность
токенов.
● Надёжность и архитектура — отсутствие крашей, обработка ошибок,
масштабируемость (можно добавить новый миниапп без переделок), приятные
бонусы вроде логов или документации

Ниже финальное ТЗ, уже с учетом модели Realm как в Keycloak, self-hosted запуска, SSO, ролей, SDK и разделения задач между участниками команды.
Техническое задание
Технологическая платформа для MiniApp/WebView

1. Общее описание проекта

Необходимо разработать self-hosted платформу для централизованного управления miniapp-приложениями, которые могут встраиваться во внешние host-приложения через WebView/iframe.

Платформа должна позволять:

    запускаться в инфраструктуре заказчика;

    создавать изолированные пространства — Realm;

    выдавать каждому Realm собственные credentials;

    добавлять, публиковать, останавливать и удалять miniapp;

    управлять доступами к miniapp через роли Realm;

    связывать внешние роли host-приложения с внутренними ролями Realm;

    обеспечивать бесшовную авторизацию пользователей в miniapp;

    предоставлять SDK для host-приложений;

    собирать логи, аудит и статистику.

Ключевая идея:

Host App не интегрируется с каждым miniapp отдельно.

Host App интегрируется один раз с платформой через SDK.

Дальше администратор через админку добавляет miniapp в Realm,
настраивает доступы и публикует их без изменения кода host-приложения.

2. Основная архитектурная модель
   2.1. Platform

Глобальная self-hosted платформа.

Содержит:

    root-пользователя;

    пользователей платформы;

    Realms;

    глобальный каталог miniapp;

    админку;

    auth-модуль;

    runtime API;

    SDK API;

    аудит;

    статистику.

2.2. Realm

Realm — изолированное пространство конкретного host-приложения или группы host-приложений.

Пример:

Realm: bank-mobile
Realm: telecom-app
Realm: fintech-demo

Внутри Realm находятся:

- Realm clients
- MiniApps
- Realm roles
- External role mappings
- Access policies
- Sessions
- Audit
- Statistics

  2.3. Realm Client

Realm Client — это клиентские credentials для backend-сервиса host-приложения.

При создании Realm платформа генерирует:

realmCode
clientId
clientSecret

Пример:

{
"realmCode": "bank-mobile",
"clientId": "bank-mobile-backend",
"clientSecret": "generated-secret"
}

clientSecret показывается только один раз при создании или ротации.

В базе хранится только hash.
2.4. MiniApp

MiniApp — мини-приложение, которое открывается внутри WebView/iframe.

MiniApp может быть:

DRAFT — создано, но недоступно пользователям
PUBLISHED — опубликовано и доступно
STOPPED — временно остановлено
DELETED — логически удалено

MiniApp содержит:

code
name
description
entryUrl
backendUrl
iconUrl
metadata
status
accessPolicy

2.5. Realm Roles

Realm Roles — внутренние канонические роли внутри Realm.

Например:

USER
PREMIUM_CLIENT
VIP
EMPLOYEE
MANAGER

Именно эти роли используются при настройке доступа к miniapp.

При создании miniapp администратор выбирает роли из списка Realm Roles, а не вводит произвольные роли вручную.
2.6. External Role Mapping

Host-приложение может присылать свои собственные роли:

CLIENT
MB_PREMIUM
BANK_VIP_2025
STAFF

Платформа должна позволять настроить mapping:

CLIENT -> USER
MB_PREMIUM -> PREMIUM_CLIENT
BANK_VIP_2025 -> VIP
STAFF -> EMPLOYEE

Итоговая цепочка доступа:

Host user roles
↓
External Role Mapping
↓
Realm Roles
↓
MiniApp Access Policy
↓
Allow / Deny launch

3. Self-hosted запуск платформы

Платформа должна запускаться через Docker/Docker Compose.

При первом запуске сервис получает начальные параметры через env:

PLATFORM_ADMIN_USERNAME=admin
PLATFORM_ADMIN_PASSWORD=strong-password
PLATFORM_BACKEND_SECRET_KEY=very-long-secret-key

Эти параметры используются так:

PLATFORM_ADMIN_USERNAME — логин первого root/admin пользователя
PLATFORM_ADMIN_PASSWORD — пароль первого root/admin пользователя
PLATFORM_BACKEND_SECRET_KEY — секрет backend'а для подписи JWT/HMAC

Требования:

    пароль администратора не хранится в открытом виде;

    при первом запуске создается root-пользователь;

    при повторном запуске root-пользователь не пересоздается;

    секреты не выводятся в логи;

    если обязательные env отсутствуют, сервис должен завершить запуск с понятной ошибкой.

4. Пользователи платформы и роли
   4.1. Root-пользователь

Root создается при первом запуске платформы.

Root может:

- создавать пользователей платформы;
- создавать Realm;
- удалять Realm;
- назначать роли пользователям;
- управлять всеми miniapp;
- смотреть глобальный аудит;
- смотреть глобальную статистику;
- управлять настройками платформы.

  4.2. Пользователи платформы

Root может создавать других пользователей платформы.

Пользователь может иметь:

- глобальные роли;
- роли внутри конкретных Realm.

Пример:

user: ivan@example.com

global roles:

- PLATFORM_AUDITOR

realm roles:
bank-mobile:

- REALM_ADMIN
- MINIAPP_MANAGER

telecom-app:

- VIEWER

  4.3. Глобальные роли

ROOT
PLATFORM_ADMIN
PLATFORM_AUDITOR

4.4. Realm management roles

REALM_OWNER
REALM_ADMIN
MINIAPP_MANAGER
ACCESS_MANAGER
VIEWER

Пример прав:

REALM_OWNER:

- полное управление Realm

REALM_ADMIN:

- управление настройками Realm
- управление miniapp
- управление ролями
- просмотр статистики

MINIAPP_MANAGER:

- создание miniapp
- редактирование miniapp
- публикация/остановка miniapp

ACCESS_MANAGER:

- управление Realm Roles
- управление External Role Mapping
- управление Access Policies

VIEWER:

- только просмотр

5. Access Policy для MiniApp

При создании miniapp администратор выбирает тип доступа.
5.1. PUBLIC_IN_REALM

MiniApp доступен любому пользователю, пришедшему из этого Realm.

Требуется только валидный launch-запрос от host-приложения.

5.2. AUTHENTICATED

MiniApp доступен любому авторизованному пользователю host-приложения.

Требуется externalUserId.

5.3. ROLE_BASED

MiniApp доступен пользователям с определенными Realm Roles.

Пример:

{
"accessType": "ROLE_BASED",
"roleMatchMode": "ANY",
"requiredRoles": ["PREMIUM_CLIENT", "VIP"]
}

Режимы:

ANY — достаточно одной роли
ALL — нужны все выбранные роли

6. Основной runtime flow
   6.1. Создание Realm

Root или Platform Admin создает Realm:

Realm code: bank-mobile
Name: Bank Mobile

Платформа создает:

realmCode
clientId
clientSecret

Эти данные передаются backend-сервису host-приложения.
6.2. Настройка Realm

Внутри Realm администратор:

1. Создает Realm Roles.
2. Настраивает External Role Mapping.
3. Добавляет MiniApps.
4. Настраивает Access Policy для каждого MiniApp.
5. Публикует MiniApps.

6.3. Host App получает service token

Host App Service вызывает:

POST /api/realms/{realmCode}/auth/token
Content-Type: application/json

{
"clientId": "bank-mobile-backend",
"clientSecret": "secret"
}

Платформа возвращает:

{
"accessToken": "host-service-token",
"expiresIn": 900,
"tokenType": "Bearer"
}

Host service token используется только backend'ом host-приложения.

Его нельзя отдавать в мобильное приложение, web frontend или miniapp.
6.4. Host App получает каталог MiniApps

GET /api/realms/{realmCode}/miniapps/catalog
Authorization: Bearer host-service-token

Платформа возвращает только опубликованные miniapp данного Realm.
6.5. Host App запускает MiniApp

Когда пользователь нажимает miniapp, Host App Service вызывает:

POST /api/realms/{realmCode}/miniapps/{miniAppCode}/launch
Authorization: Bearer host-service-token
Content-Type: application/json

{
"user": {
"externalUserId": "user-123",
"email": "user@mail.com",
"roles": ["MB_PREMIUM", "CARD_OWNER"],
"groups": ["vip-segment"],
"attributes": {
"segment": "premium",
"city": "Kazan"
}
},
"device": {
"platform": "ios",
"deviceId": "device-abc"
},
"context": {
"theme": "dark",
"locale": "ru"
}
}

Платформа:

1. Проверяет host service token.
2. Проверяет Realm.
3. Проверяет MiniApp.
4. Проверяет статус MiniApp.
5. Преобразует внешние роли host в Realm Roles.
6. Проверяет Access Policy.
7. Создает одноразовый launch ticket.

Ответ:

{
"launchUrl": "https://miniapp.example.com/start?ticket=one-time-ticket",
"ticketExpiresIn": 60
}

6.6. MiniApp открывается в WebView

Host App Client открывает:

https://miniapp.example.com/start?ticket=one-time-ticket

В URL передается только одноразовый ticket.

Нельзя передавать в URL:

accessToken
refreshToken
clientSecret
password

6.7. MiniApp обменивает ticket на сессию

MiniApp вызывает:

POST /api/realms/{realmCode}/sso/exchange
Content-Type: application/json

{
"ticket": "one-time-ticket",
"miniAppCode": "credit-calculator"
}

Платформа проверяет:

1. Ticket существует.
2. Ticket не истек.
3. Ticket еще не использован.
4. Ticket принадлежит нужному Realm.
5. Ticket принадлежит нужному MiniApp.
6. MiniApp не остановлен.

Ответ:

{
"accessToken": "miniapp-access-token",
"refreshToken": "miniapp-refresh-token",
"expiresIn": 900,
"user": {
"externalUserId": "user-123",
"email": "user@mail.com",
"realmRoles": ["USER", "PREMIUM_CLIENT"]
},
"realm": {
"code": "bank-mobile"
},
"miniApp": {
"code": "credit-calculator"
}
}

6.8. Logout

Когда пользователь выходит из Host App:

POST /api/realms/{realmCode}/sessions/logout
Authorization: Bearer host-service-token
Content-Type: application/json

{
"externalUserId": "user-123"
}

Платформа:

1. Находит активные miniapp-сессии пользователя.
2. Помечает их как REVOKED.
3. Инвалидирует refresh tokens.
4. Пишет audit log.
5. При необходимости отправляет logout event.

6. Основные сущности базы данных
   realms

CREATE TABLE realms (
id UUID PRIMARY KEY,
code VARCHAR(100) UNIQUE NOT NULL,
name VARCHAR(255) NOT NULL,
description TEXT,
status VARCHAR(50) NOT NULL,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

realm_clients

CREATE TABLE realm_clients (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
client_id VARCHAR(255) UNIQUE NOT NULL,
client_secret_hash VARCHAR(255) NOT NULL,
status VARCHAR(50) NOT NULL,
scopes JSONB,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

platform_users

CREATE TABLE platform_users (
id UUID PRIMARY KEY,
username VARCHAR(255) UNIQUE NOT NULL,
email VARCHAR(255) UNIQUE,
password_hash VARCHAR(255) NOT NULL,
status VARCHAR(50) NOT NULL,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

user_global_roles

CREATE TABLE user_global_roles (
id UUID PRIMARY KEY,
user_id UUID NOT NULL REFERENCES platform_users(id),
role_code VARCHAR(100) NOT NULL
);

user_realm_roles

CREATE TABLE user_realm_roles (
id UUID PRIMARY KEY,
user_id UUID NOT NULL REFERENCES platform_users(id),
realm_id UUID NOT NULL REFERENCES realms(id),
role_code VARCHAR(100) NOT NULL
);

realm_roles

CREATE TABLE realm_roles (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
code VARCHAR(100) NOT NULL,
name VARCHAR(255) NOT NULL,
description TEXT,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL,
UNIQUE (realm_id, code)
);

external_role_mappings

CREATE TABLE external_role_mappings (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
external_role VARCHAR(255) NOT NULL,
realm_role_code VARCHAR(100) NOT NULL,
source VARCHAR(50) NOT NULL,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL,
UNIQUE (realm_id, external_role)
);

mini_apps

CREATE TABLE mini_apps (
id UUID PRIMARY KEY,
code VARCHAR(100) UNIQUE NOT NULL,
name VARCHAR(255) NOT NULL,
description TEXT,
icon_url TEXT,
default_entry_url TEXT,
default_backend_url TEXT,
metadata JSONB,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

realm_mini_apps

CREATE TABLE realm_mini_apps (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
mini_app_id UUID NOT NULL REFERENCES mini_apps(id),
entry_url TEXT NOT NULL,
backend_url TEXT,
status VARCHAR(50) NOT NULL,
settings JSONB,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

miniapp_access_policies

CREATE TABLE miniapp_access_policies (
id UUID PRIMARY KEY,
realm_mini_app_id UUID NOT NULL REFERENCES realm_mini_apps(id),
access_type VARCHAR(50) NOT NULL,
role_match_mode VARCHAR(20),
required_roles JSONB,
required_groups JSONB,
required_attributes JSONB,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

launch_tickets

CREATE TABLE launch_tickets (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
client_id UUID NOT NULL REFERENCES realm_clients(id),
realm_mini_app_id UUID NOT NULL REFERENCES realm_mini_apps(id),
external_user_id VARCHAR(255) NOT NULL,
ticket_hash VARCHAR(255) UNIQUE NOT NULL,
user_context JSONB,
launch_context JSONB,
expires_at TIMESTAMP NOT NULL,
used_at TIMESTAMP NULL,
created_at TIMESTAMP NOT NULL
);

miniapp_sessions

CREATE TABLE miniapp_sessions (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
realm_mini_app_id UUID NOT NULL REFERENCES realm_mini_apps(id),
external_user_id VARCHAR(255) NOT NULL,
refresh_token_hash VARCHAR(255),
status VARCHAR(50) NOT NULL,
expires_at TIMESTAMP NOT NULL,
revoked_at TIMESTAMP NULL,
created_at TIMESTAMP NOT NULL
);

8. API платформы
   8.1. Admin Auth

POST /api/admin/auth/login
POST /api/admin/auth/refresh
POST /api/admin/auth/logout

8.2. Users

POST /api/admin/users
GET /api/admin/users
GET /api/admin/users/{id}
PATCH /api/admin/users/{id}
DELETE /api/admin/users/{id}

POST /api/admin/users/{id}/global-roles
POST /api/admin/users/{id}/realm-roles
DELETE /api/admin/users/{id}/realm-roles/{roleId}

8.3. Realms

POST /api/admin/realms
GET /api/admin/realms
GET /api/admin/realms/{realmCode}
PATCH /api/admin/realms/{realmCode}
DELETE /api/admin/realms/{realmCode}

8.4. Realm Clients

POST /api/admin/realms/{realmCode}/clients
GET /api/admin/realms/{realmCode}/clients
POST /api/admin/realms/{realmCode}/clients/{clientId}/rotate-secret
POST /api/admin/realms/{realmCode}/clients/{clientId}/block

8.5. Realm Roles

POST /api/admin/realms/{realmCode}/roles
GET /api/admin/realms/{realmCode}/roles
PATCH /api/admin/realms/{realmCode}/roles/{roleCode}
DELETE /api/admin/realms/{realmCode}/roles/{roleCode}

8.6. External Role Mapping

POST /api/admin/realms/{realmCode}/role-mappings
GET /api/admin/realms/{realmCode}/role-mappings
PATCH /api/admin/realms/{realmCode}/role-mappings/{id}
DELETE /api/admin/realms/{realmCode}/role-mappings/{id}

8.7. MiniApps

POST /api/admin/miniapps
GET /api/admin/miniapps
GET /api/admin/miniapps/{miniAppCode}
PATCH /api/admin/miniapps/{miniAppCode}
DELETE /api/admin/miniapps/{miniAppCode}

8.8. Realm MiniApps

POST /api/admin/realms/{realmCode}/miniapps
GET /api/admin/realms/{realmCode}/miniapps
GET /api/admin/realms/{realmCode}/miniapps/{miniAppCode}
PATCH /api/admin/realms/{realmCode}/miniapps/{miniAppCode}

POST /api/admin/realms/{realmCode}/miniapps/{miniAppCode}/publish
POST /api/admin/realms/{realmCode}/miniapps/{miniAppCode}/stop
DELETE /api/admin/realms/{realmCode}/miniapps/{miniAppCode}

8.9. Runtime API

POST /api/realms/{realmCode}/auth/token

GET /api/realms/{realmCode}/miniapps/catalog

POST /api/realms/{realmCode}/miniapps/{miniAppCode}/launch

POST /api/realms/{realmCode}/sso/exchange

POST /api/realms/{realmCode}/auth/refresh

POST /api/realms/{realmCode}/sessions/logout

POST /api/realms/{realmCode}/auth/introspect

9. ТЗ для frontend-разработчика
   9.1. Нужно разработать административную панель

Frontend должен позволять управлять платформой через UI.

Основные разделы:

1. Login
2. Dashboard
3. Users
4. Realms
5. Realm details
6. Realm clients
7. Realm roles
8. External role mappings
9. MiniApps
10. Realm MiniApps
11. Access Policies
12. Audit
13. Statistics

9.2. Login

Форма входа:

username
password

После входа frontend хранит admin access token.

Желательно:

access token — в memory
refresh token — httpOnly cookie или безопасный механизм

9.3. Dashboard

Показать:

- количество Realms;
- количество MiniApps;
- количество опубликованных MiniApps;
- количество активных сессий;
- последние audit events;
- ошибки запуска miniapp.

  9.4. Users

Функциональность:

- список пользователей платформы;
- создание пользователя;
- редактирование пользователя;
- блокировка пользователя;
- назначение global roles;
- назначение realm roles;
- просмотр ролей пользователя по Realm.

  9.5. Realms

Функциональность:

- список Realm;
- создание Realm;
- редактирование Realm;
- удаление/деактивация Realm;
- просмотр статуса Realm.

При создании Realm показывать сгенерированные credentials:

realmCode
clientId
clientSecret

clientSecret показать только один раз.
9.6. Realm Clients

Функциональность:

- список клиентов Realm;
- создание клиента;
- блокировка клиента;
- ротация clientSecret;
- просмотр scopes.

  9.7. Realm Roles

Функциональность:

- список ролей Realm;
- создание роли;
- редактирование роли;
- удаление роли;

Пример ролей:

USER
PREMIUM_CLIENT
VIP
EMPLOYEE

9.8. External Role Mapping

Функциональность:

- список mapping;
- создание mapping;
- редактирование mapping;
- удаление mapping.

Форма:

External role: MB_PREMIUM
Realm role: PREMIUM_CLIENT
Source: HOST_ROLE

Realm role выбирается из списка ролей текущего Realm.
9.9. MiniApps

Глобальный каталог miniapp.

Функциональность:

- создать miniapp;
- редактировать miniapp;
- удалить miniapp;
- загрузить iconUrl;
- указать metadata;
- указать defaultEntryUrl/defaultBackendUrl.

  9.10. Realm MiniApps

MiniApp, подключенные к конкретному Realm.

Функциональность:

- подключить miniapp к Realm;
- указать entryUrl;
- указать backendUrl;
- настроить access policy;
- опубликовать miniapp;
- остановить miniapp;
- удалить miniapp из Realm.

  9.11. Настройка Access Policy

При создании или редактировании Realm MiniApp frontend должен дать выбрать:

PUBLIC_IN_REALM
AUTHENTICATED
ROLE_BASED

Если выбран ROLE_BASED, показывать:

- multiselect Realm Roles;
- режим ANY / ALL.

Если Realm Roles отсутствуют, показывать предупреждение:

В Realm еще не созданы роли. Создайте роли, чтобы настроить доступ по ролям.

9.12. Audit

Показать таблицу событий:

time
actor
realm
action
resourceType
resourceId
status
ip

Примеры событий:

REALM_CREATED
MINIAPP_PUBLISHED
CLIENT_SECRET_ROTATED
LAUNCH_DENIED
LAUNCH_SUCCESS
SSO_EXCHANGE_SUCCESS
SSO_EXCHANGE_FAILED

9.13. Statistics

Показать:

- количество запусков miniapp;
- топ miniapp по запускам;
- ошибки запуска;
- активные сессии;
- запуски по Realm;
- запуски по дням.

10. ТЗ для разработчика Auth

Ответственный за всю авторизацию и безопасность.
10.1. Bootstrap root-пользователя

Реализовать запуск с env:

PLATFORM_ADMIN_USERNAME
PLATFORM_ADMIN_PASSWORD
PLATFORM_BACKEND_SECRET_KEY

При первом запуске:

1. Проверить наличие обязательных env.
2. Создать root-пользователя.
3. Захэшировать пароль.
4. Сохранить пользователя в БД.

При повторном запуске:

- не пересоздавать root;
- не перетирать пароль.

  10.2. Admin Auth

Реализовать:

POST /api/admin/auth/login
POST /api/admin/auth/refresh
POST /api/admin/auth/logout

Требования:

- password hash через BCrypt/Argon2;
- access token с коротким TTL;
- refresh token с возможностью revoke;
- проверка global roles и realm roles;
- запрет доступа заблокированным пользователям.

  10.3. Realm Client Auth

Реализовать:

POST /api/realms/{realmCode}/auth/token

Flow:

realmCode + clientId + clientSecret -> host service token

Проверки:

- Realm существует;
- Realm активен;
- Client существует;
- Client принадлежит Realm;
- Client активен;
- clientSecret корректный.

Payload host token:

{
"sub": "bank-mobile-backend",
"type": "REALM_CLIENT_TOKEN",
"realm": "bank-mobile",
"scopes": [
"miniapp:catalog",
"miniapp:launch",
"session:logout"
]
}

10.4. Launch Ticket

Реализовать генерацию одноразового launch ticket.

Требования:

- TTL 30-60 секунд;
- используется только один раз;
- хранится в базе только как hash/HMAC;
- привязан к Realm;
- привязан к Client;
- привязан к MiniApp;
- привязан к externalUserId;
- после exchange помечается как used.

Нельзя хранить raw ticket в БД.
10.5. SSO Exchange

Реализовать:

POST /api/realms/{realmCode}/sso/exchange

Проверки:

- ticket существует;
- ticket не истек;
- ticket не использован;
- ticket принадлежит Realm;
- ticket принадлежит MiniApp;
- MiniApp опубликован;
- Realm активен.

После успешного exchange:

- пометить ticket как used;
- создать miniapp session;
- выдать miniapp access token;
- выдать refresh token;
- записать audit event.

  10.6. Refresh Token

Реализовать:

POST /api/realms/{realmCode}/auth/refresh

Требования:

- refresh token хранить в БД только как hash;
- поддержать revoke;
- не выдавать новый access token, если session revoked;
- проверять Realm и MiniApp.

  10.7. Logout / revoke sessions

Реализовать:

POST /api/realms/{realmCode}/sessions/logout

Flow:

Host App Service вызывает logout при выходе пользователя из host-приложения.

Платформа должна:

- найти все miniapp-сессии пользователя в Realm;
- пометить их как REVOKED;
- инвалидировать refresh tokens;
- записать audit event.

  10.8. Access Control

Auth-разработчик должен реализовать проверку прав:

- global roles;
- realm management roles;
- scopes host service token;
- miniapp access policy;
- external role mapping.

При launch:

external roles -> realm roles -> policy check

Если роль host не замаплена:

- не давать дополнительных прав;
- можно сохранить ее как observed/unmapped role, если будет реализовано.

11. ТЗ для разработчика SDK и Observability
    11.1. SDK

Нужно разработать SDK, который скрывает прямую работу с API платформы.

Минимальный SDK для backend host-приложения.

Пример использования:

MiniAppPlatformClient client = MiniAppPlatformClient.builder()
.platformUrl("https://platform.example.com")
.realmCode("bank-mobile")
.clientId("bank-mobile-backend")
.clientSecret("secret")
.build();

List<MiniAppInfo> catalog = client.getCatalog();

LaunchResult launch = client.launchMiniApp(
"credit-calculator",
UserContext.builder()
.externalUserId("user-123")
.email("user@mail.com")
.roles(List.of("MB_PREMIUM"))
.groups(List.of("vip-segment"))
.build()
);

11.2. SDK методы

SDK должен поддерживать:

HostToken getToken();

List<MiniAppInfo> getCatalog();

LaunchResult launchMiniApp(String miniAppCode, UserContext userContext);

void logoutUser(String externalUserId);

void trackEvent(String miniAppCode, String eventName, Map<String, Object> payload);

11.3. SDK требования

SDK должен:

- автоматически получать host service token;
- кэшировать host service token до истечения TTL;
- обновлять token при истечении;
- скрывать HTTP-запросы от разработчика host app;
- возвращать понятные ошибки;
- поддерживать timeout;
- поддерживать retry для безопасных запросов;
- логировать requestId/correlationId;
- не логировать clientSecret и токены.

  11.4. WebView Bridge

SDK или вспомогательный frontend-модуль должен поддерживать события между MiniApp и Host App.

Примеры событий:

{
"type": "MINIAPP_READY"
}

{
"type": "CLOSE_MINIAPP"
}

{
"type": "NAVIGATE_BACK"
}

{
"type": "ERROR",
"payload": {
"code": "AUTH_FAILED",
"message": "Authorization failed"
}
}

11.5. Observability

Нужно реализовать сбор технических логов, audit events и статистики.
11.6. Audit events

Писать события:

USER_CREATED
USER_ROLE_ASSIGNED
REALM_CREATED
REALM_UPDATED
REALM_DELETED
CLIENT_CREATED
CLIENT_SECRET_ROTATED
MINIAPP_CREATED
MINIAPP_CONNECTED_TO_REALM
MINIAPP_PUBLISHED
MINIAPP_STOPPED
MINIAPP_DELETED
ROLE_MAPPING_CREATED
LAUNCH_SUCCESS
LAUNCH_DENIED
SSO_EXCHANGE_SUCCESS
SSO_EXCHANGE_FAILED
SESSION_REVOKED

Audit event должен содержать:

id
timestamp
actorType
actorId
realmCode
action
resourceType
resourceId
status
ip
userAgent
metadata

11.7. Technical logs

Логировать:

- ошибки авторизации;
- ошибки launch;
- ошибки exchange;
- ошибки обращения к БД;
- ошибки SDK API;
- requestId;
- realmCode;
- miniAppCode.

Не логировать:

- password;
- clientSecret;
- accessToken;
- refreshToken;
- launchTicket;

  11.8. Metrics

Собирать метрики:

miniapp_launch_total
miniapp_launch_denied_total
sso_exchange_total
sso_exchange_failed_total
active_sessions_count
realm_count
published_miniapps_count
auth_token_issued_total

11.9. Statistics API

Реализовать endpoints:

GET /api/admin/statistics/overview
GET /api/admin/statistics/realms/{realmCode}
GET /api/admin/statistics/miniapps/{miniAppCode}
GET /api/admin/audit

12. ТЗ для разработчика основной бизнес-логики

Этот человек отвечает за все, что не относится напрямую к auth, SDK и frontend.
12.1. Realm Management

Реализовать:

- создание Realm;
- редактирование Realm;
- деактивация Realm;
- удаление Realm;
- проверка уникальности realmCode;
- статусы Realm.

Статусы:

ACTIVE
DISABLED
DELETED

12.2. Realm Clients

Реализовать:

- создание clientId/clientSecret;
- hash clientSecret;
- ротация clientSecret;
- блокировка client;
- scopes для client.

  12.3. Platform Users

Реализовать:

- CRUD пользователей платформы;
- назначение global roles;
- назначение realm roles;
- блокировка пользователей;
- проверка прав на выполнение операций.

  12.4. Realm Roles

Реализовать:

- создание Realm Role;
- редактирование Realm Role;
- удаление Realm Role;
- запрет удаления роли, если она используется в access policy.

  12.5. External Role Mapping

Реализовать:

- создание mapping;
- редактирование mapping;
- удаление mapping;
- получение списка mapping для Realm.

Дополнительно можно реализовать observed roles:

- сохранять неизвестные роли, пришедшие от host;
- показывать их в админке как UNMAPPED;
- не давать по ним доступ автоматически.

  12.6. MiniApp Catalog

Реализовать глобальный каталог miniapp:

- создание miniapp;
- редактирование miniapp;
- удаление miniapp;
- metadata;
- iconUrl;
- defaultEntryUrl;
- defaultBackendUrl.

  12.7. Realm MiniApps

Реализовать подключение miniapp к Realm:

- добавить miniapp в Realm;
- переопределить entryUrl;
- переопределить backendUrl;
- настроить status;
- настроить access policy;
- опубликовать;
- остановить;
- удалить из Realm.

  12.8. Runtime Catalog

Реализовать:

GET /api/realms/{realmCode}/miniapps/catalog

Возвращать только miniapp, которые:

- принадлежат Realm;
- имеют status PUBLISHED;
- не удалены;
- доступны текущему Realm Client.

  12.9. Launch Logic

Реализовать бизнес-логику launch:

1. Получить Realm.
2. Проверить Realm status.
3. Получить MiniApp.
4. Проверить MiniApp status.
5. Получить user context.
6. Применить external role mapping.
7. Получить Realm Roles пользователя.
8. Проверить access policy.
9. Создать launch ticket.
10. Вернуть launchUrl.
11. Записать audit/statistics.

12.10. Access Policy Evaluation

Реализовать сервис:

AccessDecision evaluate(
Realm realm,
RealmMiniApp miniApp,
UserLaunchContext userContext
);

Возможные ответы:

ALLOW
DENY

Причины DENY:

REALM_DISABLED
MINIAPP_NOT_FOUND
MINIAPP_NOT_PUBLISHED
USER_NOT_AUTHENTICATED
REQUIRED_ROLE_MISSING
POLICY_NOT_CONFIGURED

13. Критерии приемки
    13.1. Self-hosted запуск

Готово, если:

- сервис запускается через Docker/Docker Compose;
- root создается из env;
- пароль root хранится в hash;
- backend secret key обязателен;
- секреты не выводятся в логи;
- при повторном запуске root не пересоздается.

  13.2. Realm

Готово, если:

- root может создать Realm;
- при создании Realm создается clientId/clientSecret;
- Realm изолирует miniapp, роли, mapping и статистику;
- host service token работает только внутри своего Realm.

  13.3. MiniApp Management

Готово, если:

- можно создать miniapp;
- можно подключить miniapp к Realm;
- можно опубликовать miniapp;
- можно остановить miniapp;
- остановленный miniapp нельзя открыть;
- удаленный miniapp не отображается в каталоге.

  13.4. Role Mapping

Готово, если:

- внутри Realm можно создать Realm Roles;
- можно создать mapping externalRole -> realmRole;
- miniapp access policy использует Realm Roles;
- неизвестные host-роли не дают доступ автоматически.

  13.5. SSO

Готово, если:

- Host App получает host service token;
- Host App создает launch session;
- Platform выдает одноразовый launch ticket;
- MiniApp обменивает ticket на сессию;
- ticket нельзя использовать повторно;
- ticket истекает через короткое время;
- access token не передается в URL;
- при logout из Host App miniapp-сессии отзываются.

  13.6. SDK

Готово, если:

- SDK получает host service token;
- SDK получает каталог miniapp;
- SDK запускает miniapp;
- SDK возвращает launchUrl;
- SDK умеет logout пользователя;
- SDK скрывает HTTP API платформы;
- SDK не логирует секреты.

  13.7. Observability

Готово, если:

- пишется audit log;
- пишутся технические логи;
- есть requestId/correlationId;
- есть статистика запусков;
- есть статистика ошибок;
- можно посмотреть аудит в админке.

14. MVP-объем

Для первой версии достаточно реализовать:

1. Self-hosted запуск.
2. Root user bootstrap.
3. Admin login.
4. CRUD пользователей платформы.
5. CRUD Realm.
6. Realm client credentials.
7. CRUD Realm Roles.
8. CRUD External Role Mapping.
9. CRUD MiniApp.
10. Подключение MiniApp к Realm.
11. Publish / Stop MiniApp.
12. Runtime catalog.
13. Host service token.
14. Launch ticket.
15. SSO exchange.
16. Logout sessions.
17. Минимальный SDK.
18. Audit log.
19. Базовая статистика.

20. Итоговая формулировка проекта

Разрабатываем self-hosted платформу для управления miniapp-приложениями. Платформа строится вокруг концепции Realm — изолированного пространства host-приложения. В каждом Realm есть свои credentials, miniapp, роли, mapping внешних ролей, политики доступа, сессии и статистика.

Host-приложение интегрируется с платформой через SDK, используя realmCode, clientId и clientSecret. Для запуска miniapp host-приложение передает пользовательский контекст, платформа проверяет доступ через Role Mapping и Access Policy, после чего выдает короткоживущий одноразовый launch ticket. MiniApp обменивает ticket на свою сессию и открывается для пользователя без повторного логина.

Главное преимущество решения — новый miniapp можно добавить, настроить и опубликовать через админку без изменения кода host-приложения.

ТЗ для платформы miniapp
Вы просматриваете пользовательский контент, который может быть непроверенным или небезопасным.

Ниже финальное ТЗ, уже с учетом модели Realm как в Keycloak, self-hosted запуска, SSO, ролей, SDK и разделения задач между участниками команды.
Техническое задание
Технологическая платформа для MiniApp/WebView

1. Общее описание проекта

Необходимо разработать self-hosted платформу для централизованного управления miniapp-приложениями, которые могут встраиваться во внешние host-приложения через WebView/iframe.

Платформа должна позволять:

    запускаться в инфраструктуре заказчика;

    создавать изолированные пространства — Realm;

    выдавать каждому Realm собственные credentials;

    добавлять, публиковать, останавливать и удалять miniapp;

    управлять доступами к miniapp через роли Realm;

    связывать внешние роли host-приложения с внутренними ролями Realm;

    обеспечивать бесшовную авторизацию пользователей в miniapp;

    предоставлять SDK для host-приложений;

    собирать логи, аудит и статистику.

Ключевая идея:

Host App не интегрируется с каждым miniapp отдельно.

Host App интегрируется один раз с платформой через SDK.

Дальше администратор через админку добавляет miniapp в Realm,
настраивает доступы и публикует их без изменения кода host-приложения.

2. Основная архитектурная модель
   2.1. Platform

Глобальная self-hosted платформа.

Содержит:

    root-пользователя;

    пользователей платформы;

    Realms;

    глобальный каталог miniapp;

    админку;

    auth-модуль;

    runtime API;

    SDK API;

    аудит;

    статистику.

2.2. Realm

Realm — изолированное пространство конкретного host-приложения или группы host-приложений.

Пример:

Realm: bank-mobile
Realm: telecom-app
Realm: fintech-demo

Внутри Realm находятся:

- Realm clients
- MiniApps
- Realm roles
- External role mappings
- Access policies
- Sessions
- Audit
- Statistics

  2.3. Realm Client

Realm Client — это клиентские credentials для backend-сервиса host-приложения.

При создании Realm платформа генерирует:

realmCode
clientId
clientSecret

Пример:

{
"realmCode": "bank-mobile",
"clientId": "bank-mobile-backend",
"clientSecret": "generated-secret"
}

clientSecret показывается только один раз при создании или ротации.

В базе хранится только hash.
2.4. MiniApp

MiniApp — мини-приложение, которое открывается внутри WebView/iframe.

MiniApp может быть:

DRAFT — создано, но недоступно пользователям
PUBLISHED — опубликовано и доступно
STOPPED — временно остановлено
DELETED — логически удалено

MiniApp содержит:

code
name
description
entryUrl
backendUrl
iconUrl
metadata
status
accessPolicy

2.5. Realm Roles

Realm Roles — внутренние канонические роли внутри Realm.

Например:

USER
PREMIUM_CLIENT
VIP
EMPLOYEE
MANAGER

Именно эти роли используются при настройке доступа к miniapp.

При создании miniapp администратор выбирает роли из списка Realm Roles, а не вводит произвольные роли вручную.
2.6. External Role Mapping

Host-приложение может присылать свои собственные роли:

CLIENT
MB_PREMIUM
BANK_VIP_2025
STAFF

Платформа должна позволять настроить mapping:

CLIENT -> USER
MB_PREMIUM -> PREMIUM_CLIENT
BANK_VIP_2025 -> VIP
STAFF -> EMPLOYEE

Итоговая цепочка доступа:

Host user roles
↓
External Role Mapping
↓
Realm Roles
↓
MiniApp Access Policy
↓
Allow / Deny launch

3. Self-hosted запуск платформы

Платформа должна запускаться через Docker/Docker Compose.

При первом запуске сервис получает начальные параметры через env:

PLATFORM_ADMIN_USERNAME=admin
PLATFORM_ADMIN_PASSWORD=strong-password
PLATFORM_BACKEND_SECRET_KEY=very-long-secret-key

Эти параметры используются так:

PLATFORM_ADMIN_USERNAME — логин первого root/admin пользователя
PLATFORM_ADMIN_PASSWORD — пароль первого root/admin пользователя
PLATFORM_BACKEND_SECRET_KEY — секрет backend'а для подписи JWT/HMAC

Требования:

    пароль администратора не хранится в открытом виде;

    при первом запуске создается root-пользователь;

    при повторном запуске root-пользователь не пересоздается;

    секреты не выводятся в логи;

    если обязательные env отсутствуют, сервис должен завершить запуск с понятной ошибкой.

4. Пользователи платформы и роли
   4.1. Root-пользователь

Root создается при первом запуске платформы.

Root может:

- создавать пользователей платформы;
- создавать Realm;
- удалять Realm;
- назначать роли пользователям;
- управлять всеми miniapp;
- смотреть глобальный аудит;
- смотреть глобальную статистику;
- управлять настройками платформы.

  4.2. Пользователи платформы

Root может создавать других пользователей платформы.

Пользователь может иметь:

- глобальные роли;
- роли внутри конкретных Realm.

Пример:

user: ivan@example.com

global roles:

- PLATFORM_AUDITOR

realm roles:
bank-mobile:

- REALM_ADMIN
- MINIAPP_MANAGER

telecom-app:

- VIEWER

  4.3. Глобальные роли

ROOT
PLATFORM_ADMIN
PLATFORM_AUDITOR

4.4. Realm management roles

REALM_OWNER
REALM_ADMIN
MINIAPP_MANAGER
ACCESS_MANAGER
VIEWER

Пример прав:

REALM_OWNER:

- полное управление Realm

REALM_ADMIN:

- управление настройками Realm
- управление miniapp
- управление ролями
- просмотр статистики

MINIAPP_MANAGER:

- создание miniapp
- редактирование miniapp
- публикация/остановка miniapp

ACCESS_MANAGER:

- управление Realm Roles
- управление External Role Mapping
- управление Access Policies

VIEWER:

- только просмотр

5. Access Policy для MiniApp

При создании miniapp администратор выбирает тип доступа.
5.1. PUBLIC_IN_REALM

MiniApp доступен любому пользователю, пришедшему из этого Realm.

Требуется только валидный launch-запрос от host-приложения.

5.2. AUTHENTICATED

MiniApp доступен любому авторизованному пользователю host-приложения.

Требуется externalUserId.

5.3. ROLE_BASED

MiniApp доступен пользователям с определенными Realm Roles.

Пример:

{
"accessType": "ROLE_BASED",
"roleMatchMode": "ANY",
"requiredRoles": ["PREMIUM_CLIENT", "VIP"]
}

Режимы:

ANY — достаточно одной роли
ALL — нужны все выбранные роли

6. Основной runtime flow
   6.1. Создание Realm

Root или Platform Admin создает Realm:

Realm code: bank-mobile
Name: Bank Mobile

Платформа создает:

realmCode
clientId
clientSecret

Эти данные передаются backend-сервису host-приложения.
6.2. Настройка Realm

Внутри Realm администратор:

1. Создает Realm Roles.
2. Настраивает External Role Mapping.
3. Добавляет MiniApps.
4. Настраивает Access Policy для каждого MiniApp.
5. Публикует MiniApps.

6.3. Host App получает service token

Host App Service вызывает:

POST /api/realms/{realmCode}/auth/token
Content-Type: application/json

{
"clientId": "bank-mobile-backend",
"clientSecret": "secret"
}

Платформа возвращает:

{
"accessToken": "host-service-token",
"expiresIn": 900,
"tokenType": "Bearer"
}

Host service token используется только backend'ом host-приложения.

Его нельзя отдавать в мобильное приложение, web frontend или miniapp.
6.4. Host App получает каталог MiniApps

GET /api/realms/{realmCode}/miniapps/catalog
Authorization: Bearer host-service-token

Платформа возвращает только опубликованные miniapp данного Realm.
6.5. Host App запускает MiniApp

Когда пользователь нажимает miniapp, Host App Service вызывает:

POST /api/realms/{realmCode}/miniapps/{miniAppCode}/launch
Authorization: Bearer host-service-token
Content-Type: application/json

{
"user": {
"externalUserId": "user-123",
"email": "user@mail.com",
"roles": ["MB_PREMIUM", "CARD_OWNER"],
"groups": ["vip-segment"],
"attributes": {
"segment": "premium",
"city": "Kazan"
}
},
"device": {
"platform": "ios",
"deviceId": "device-abc"
},
"context": {
"theme": "dark",
"locale": "ru"
}
}

Платформа:

1. Проверяет host service token.
2. Проверяет Realm.
3. Проверяет MiniApp.
4. Проверяет статус MiniApp.
5. Преобразует внешние роли host в Realm Roles.
6. Проверяет Access Policy.
7. Создает одноразовый launch ticket.

Ответ:

{
"launchUrl": "https://miniapp.example.com/start?ticket=one-time-ticket",
"ticketExpiresIn": 60
}

6.6. MiniApp открывается в WebView

Host App Client открывает:

https://miniapp.example.com/start?ticket=one-time-ticket

В URL передается только одноразовый ticket.

Нельзя передавать в URL:

accessToken
refreshToken
clientSecret
password

6.7. MiniApp обменивает ticket на сессию

MiniApp вызывает:

POST /api/realms/{realmCode}/sso/exchange
Content-Type: application/json

{
"ticket": "one-time-ticket",
"miniAppCode": "credit-calculator"
}

Платформа проверяет:

1. Ticket существует.
2. Ticket не истек.
3. Ticket еще не использован.
4. Ticket принадлежит нужному Realm.
5. Ticket принадлежит нужному MiniApp.
6. MiniApp не остановлен.

Ответ:

{
"accessToken": "miniapp-access-token",
"refreshToken": "miniapp-refresh-token",
"expiresIn": 900,
"user": {
"externalUserId": "user-123",
"email": "user@mail.com",
"realmRoles": ["USER", "PREMIUM_CLIENT"]
},
"realm": {
"code": "bank-mobile"
},
"miniApp": {
"code": "credit-calculator"
}
}

6.8. Logout

Когда пользователь выходит из Host App:

POST /api/realms/{realmCode}/sessions/logout
Authorization: Bearer host-service-token
Content-Type: application/json

{
"externalUserId": "user-123"
}

Платформа:

1. Находит активные miniapp-сессии пользователя.
2. Помечает их как REVOKED.
3. Инвалидирует refresh tokens.
4. Пишет audit log.
5. При необходимости отправляет logout event.

6. Основные сущности базы данных
   realms

CREATE TABLE realms (
id UUID PRIMARY KEY,
code VARCHAR(100) UNIQUE NOT NULL,
name VARCHAR(255) NOT NULL,
description TEXT,
status VARCHAR(50) NOT NULL,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

realm_clients

CREATE TABLE realm_clients (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
client_id VARCHAR(255) UNIQUE NOT NULL,
client_secret_hash VARCHAR(255) NOT NULL,
status VARCHAR(50) NOT NULL,
scopes JSONB,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

platform_users

CREATE TABLE platform_users (
id UUID PRIMARY KEY,
username VARCHAR(255) UNIQUE NOT NULL,
email VARCHAR(255) UNIQUE,
password_hash VARCHAR(255) NOT NULL,
status VARCHAR(50) NOT NULL,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

user_global_roles

CREATE TABLE user_global_roles (
id UUID PRIMARY KEY,
user_id UUID NOT NULL REFERENCES platform_users(id),
role_code VARCHAR(100) NOT NULL
);

user_realm_roles

CREATE TABLE user_realm_roles (
id UUID PRIMARY KEY,
user_id UUID NOT NULL REFERENCES platform_users(id),
realm_id UUID NOT NULL REFERENCES realms(id),
role_code VARCHAR(100) NOT NULL
);

realm_roles

CREATE TABLE realm_roles (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
code VARCHAR(100) NOT NULL,
name VARCHAR(255) NOT NULL,
description TEXT,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL,
UNIQUE (realm_id, code)
);

external_role_mappings

CREATE TABLE external_role_mappings (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
external_role VARCHAR(255) NOT NULL,
realm_role_code VARCHAR(100) NOT NULL,
source VARCHAR(50) NOT NULL,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL,
UNIQUE (realm_id, external_role)
);

mini_apps

CREATE TABLE mini_apps (
id UUID PRIMARY KEY,
code VARCHAR(100) UNIQUE NOT NULL,
name VARCHAR(255) NOT NULL,
description TEXT,
icon_url TEXT,
default_entry_url TEXT,
default_backend_url TEXT,
metadata JSONB,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

realm_mini_apps

CREATE TABLE realm_mini_apps (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
mini_app_id UUID NOT NULL REFERENCES mini_apps(id),
entry_url TEXT NOT NULL,
backend_url TEXT,
status VARCHAR(50) NOT NULL,
settings JSONB,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

miniapp_access_policies

CREATE TABLE miniapp_access_policies (
id UUID PRIMARY KEY,
realm_mini_app_id UUID NOT NULL REFERENCES realm_mini_apps(id),
access_type VARCHAR(50) NOT NULL,
role_match_mode VARCHAR(20),
required_roles JSONB,
required_groups JSONB,
required_attributes JSONB,
created_at TIMESTAMP NOT NULL,
updated_at TIMESTAMP NOT NULL
);

launch_tickets

CREATE TABLE launch_tickets (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
client_id UUID NOT NULL REFERENCES realm_clients(id),
realm_mini_app_id UUID NOT NULL REFERENCES realm_mini_apps(id),
external_user_id VARCHAR(255) NOT NULL,
ticket_hash VARCHAR(255) UNIQUE NOT NULL,
user_context JSONB,
launch_context JSONB,
expires_at TIMESTAMP NOT NULL,
used_at TIMESTAMP NULL,
created_at TIMESTAMP NOT NULL
);

miniapp_sessions

CREATE TABLE miniapp_sessions (
id UUID PRIMARY KEY,
realm_id UUID NOT NULL REFERENCES realms(id),
realm_mini_app_id UUID NOT NULL REFERENCES realm_mini_apps(id),
external_user_id VARCHAR(255) NOT NULL,
refresh_token_hash VARCHAR(255),
status VARCHAR(50) NOT NULL,
expires_at TIMESTAMP NOT NULL,
revoked_at TIMESTAMP NULL,
created_at TIMESTAMP NOT NULL
);

8. API платформы
   8.1. Admin Auth

POST /api/admin/auth/login
POST /api/admin/auth/refresh
POST /api/admin/auth/logout

8.2. Users

POST /api/admin/users
GET /api/admin/users
GET /api/admin/users/{id}
PATCH /api/admin/users/{id}
DELETE /api/admin/users/{id}

POST /api/admin/users/{id}/global-roles
POST /api/admin/users/{id}/realm-roles
DELETE /api/admin/users/{id}/realm-roles/{roleId}

8.3. Realms

POST /api/admin/realms
GET /api/admin/realms
GET /api/admin/realms/{realmCode}
PATCH /api/admin/realms/{realmCode}
DELETE /api/admin/realms/{realmCode}

8.4. Realm Clients

POST /api/admin/realms/{realmCode}/clients
GET /api/admin/realms/{realmCode}/clients
POST /api/admin/realms/{realmCode}/clients/{clientId}/rotate-secret
POST /api/admin/realms/{realmCode}/clients/{clientId}/block

8.5. Realm Roles

POST /api/admin/realms/{realmCode}/roles
GET /api/admin/realms/{realmCode}/roles
PATCH /api/admin/realms/{realmCode}/roles/{roleCode}
DELETE /api/admin/realms/{realmCode}/roles/{roleCode}

8.6. External Role Mapping

POST /api/admin/realms/{realmCode}/role-mappings
GET /api/admin/realms/{realmCode}/role-mappings
PATCH /api/admin/realms/{realmCode}/role-mappings/{id}
DELETE /api/admin/realms/{realmCode}/role-mappings/{id}

8.7. MiniApps

POST /api/admin/miniapps
GET /api/admin/miniapps
GET /api/admin/miniapps/{miniAppCode}
PATCH /api/admin/miniapps/{miniAppCode}
DELETE /api/admin/miniapps/{miniAppCode}

8.8. Realm MiniApps

POST /api/admin/realms/{realmCode}/miniapps
GET /api/admin/realms/{realmCode}/miniapps
GET /api/admin/realms/{realmCode}/miniapps/{miniAppCode}
PATCH /api/admin/realms/{realmCode}/miniapps/{miniAppCode}

POST /api/admin/realms/{realmCode}/miniapps/{miniAppCode}/publish
POST /api/admin/realms/{realmCode}/miniapps/{miniAppCode}/stop
DELETE /api/admin/realms/{realmCode}/miniapps/{miniAppCode}

8.9. Runtime API

POST /api/realms/{realmCode}/auth/token

GET /api/realms/{realmCode}/miniapps/catalog

POST /api/realms/{realmCode}/miniapps/{miniAppCode}/launch

POST /api/realms/{realmCode}/sso/exchange

POST /api/realms/{realmCode}/auth/refresh

POST /api/realms/{realmCode}/sessions/logout

POST /api/realms/{realmCode}/auth/introspect

9. ТЗ для frontend-разработчика
   9.1. Нужно разработать административную панель

Frontend должен позволять управлять платформой через UI.

Основные разделы:

1. Login
2. Dashboard
3. Users
4. Realms
5. Realm details
6. Realm clients
7. Realm roles
8. External role mappings
9. MiniApps
10. Realm MiniApps
11. Access Policies
12. Audit
13. Statistics

9.2. Login

Форма входа:

username
password

После входа frontend хранит admin access token.

Желательно:

access token — в memory
refresh token — httpOnly cookie или безопасный механизм

9.3. Dashboard

Показать:

- количество Realms;
- количество MiniApps;
- количество опубликованных MiniApps;
- количество активных сессий;
- последние audit events;
- ошибки запуска miniapp.

  9.4. Users

Функциональность:

- список пользователей платформы;
- создание пользователя;
- редактирование пользователя;
- блокировка пользователя;
- назначение global roles;
- назначение realm roles;
- просмотр ролей пользователя по Realm.

  9.5. Realms

Функциональность:

- список Realm;
- создание Realm;
- редактирование Realm;
- удаление/деактивация Realm;
- просмотр статуса Realm.

При создании Realm показывать сгенерированные credentials:

realmCode
clientId
clientSecret

clientSecret показать только один раз.
9.6. Realm Clients

Функциональность:

- список клиентов Realm;
- создание клиента;
- блокировка клиента;
- ротация clientSecret;
- просмотр scopes.

  9.7. Realm Roles

Функциональность:

- список ролей Realm;
- создание роли;
- редактирование роли;
- удаление роли;

Пример ролей:

USER
PREMIUM_CLIENT
VIP
EMPLOYEE

9.8. External Role Mapping

Функциональность:

- список mapping;
- создание mapping;
- редактирование mapping;
- удаление mapping.

Форма:

External role: MB_PREMIUM
Realm role: PREMIUM_CLIENT
Source: HOST_ROLE

Realm role выбирается из списка ролей текущего Realm.
9.9. MiniApps

Глобальный каталог miniapp.

Функциональность:

- создать miniapp;
- редактировать miniapp;
- удалить miniapp;
- загрузить iconUrl;
- указать metadata;
- указать defaultEntryUrl/defaultBackendUrl.

  9.10. Realm MiniApps

MiniApp, подключенные к конкретному Realm.

Функциональность:

- подключить miniapp к Realm;
- указать entryUrl;
- указать backendUrl;
- настроить access policy;
- опубликовать miniapp;
- остановить miniapp;
- удалить miniapp из Realm.

  9.11. Настройка Access Policy

При создании или редактировании Realm MiniApp frontend должен дать выбрать:

PUBLIC_IN_REALM
AUTHENTICATED
ROLE_BASED

Если выбран ROLE_BASED, показывать:

- multiselect Realm Roles;
- режим ANY / ALL.

Если Realm Roles отсутствуют, показывать предупреждение:

В Realm еще не созданы роли. Создайте роли, чтобы настроить доступ по ролям.

9.12. Audit

Показать таблицу событий:

time
actor
realm
action
resourceType
resourceId
status
ip

Примеры событий:

REALM_CREATED
MINIAPP_PUBLISHED
CLIENT_SECRET_ROTATED
LAUNCH_DENIED
LAUNCH_SUCCESS
SSO_EXCHANGE_SUCCESS
SSO_EXCHANGE_FAILED

9.13. Statistics

Показать:

- количество запусков miniapp;
- топ miniapp по запускам;
- ошибки запуска;
- активные сессии;
- запуски по Realm;
- запуски по дням.

10. ТЗ для разработчика Auth

Ответственный за всю авторизацию и безопасность.
10.1. Bootstrap root-пользователя

Реализовать запуск с env:

PLATFORM_ADMIN_USERNAME
PLATFORM_ADMIN_PASSWORD
PLATFORM_BACKEND_SECRET_KEY

При первом запуске:

1. Проверить наличие обязательных env.
2. Создать root-пользователя.
3. Захэшировать пароль.
4. Сохранить пользователя в БД.

При повторном запуске:

- не пересоздавать root;
- не перетирать пароль.

  10.2. Admin Auth

Реализовать:

POST /api/admin/auth/login
POST /api/admin/auth/refresh
POST /api/admin/auth/logout

Требования:

- password hash через BCrypt/Argon2;
- access token с коротким TTL;
- refresh token с возможностью revoke;
- проверка global roles и realm roles;
- запрет доступа заблокированным пользователям.

  10.3. Realm Client Auth

Реализовать:

POST /api/realms/{realmCode}/auth/token

Flow:

realmCode + clientId + clientSecret -> host service token

Проверки:

- Realm существует;
- Realm активен;
- Client существует;
- Client принадлежит Realm;
- Client активен;
- clientSecret корректный.

Payload host token:

{
"sub": "bank-mobile-backend",
"type": "REALM_CLIENT_TOKEN",
"realm": "bank-mobile",
"scopes": [
"miniapp:catalog",
"miniapp:launch",
"session:logout"
]
}

10.4. Launch Ticket

Реализовать генерацию одноразового launch ticket.

Требования:

- TTL 30-60 секунд;
- используется только один раз;
- хранится в базе только как hash/HMAC;
- привязан к Realm;
- привязан к Client;
- привязан к MiniApp;
- привязан к externalUserId;
- после exchange помечается как used.

Нельзя хранить raw ticket в БД.
10.5. SSO Exchange

Реализовать:

POST /api/realms/{realmCode}/sso/exchange

Проверки:

- ticket существует;
- ticket не истек;
- ticket не использован;
- ticket принадлежит Realm;
- ticket принадлежит MiniApp;
- MiniApp опубликован;
- Realm активен.

После успешного exchange:

- пометить ticket как used;
- создать miniapp session;
- выдать miniapp access token;
- выдать refresh token;
- записать audit event.

  10.6. Refresh Token

Реализовать:

POST /api/realms/{realmCode}/auth/refresh

Требования:

- refresh token хранить в БД только как hash;
- поддержать revoke;
- не выдавать новый access token, если session revoked;
- проверять Realm и MiniApp.

  10.7. Logout / revoke sessions

Реализовать:

POST /api/realms/{realmCode}/sessions/logout

Flow:

Host App Service вызывает logout при выходе пользователя из host-приложения.

Платформа должна:

- найти все miniapp-сессии пользователя в Realm;
- пометить их как REVOKED;
- инвалидировать refresh tokens;
- записать audit event.

  10.8. Access Control

Auth-разработчик должен реализовать проверку прав:

- global roles;
- realm management roles;
- scopes host service token;
- miniapp access policy;
- external role mapping.

При launch:

external roles -> realm roles -> policy check

Если роль host не замаплена:

- не давать дополнительных прав;
- можно сохранить ее как observed/unmapped role, если будет реализовано.

11. ТЗ для разработчика SDK и Observability
    11.1. SDK

Нужно разработать SDK, который скрывает прямую работу с API платформы.

Минимальный SDK для backend host-приложения.

Пример использования:

MiniAppPlatformClient client = MiniAppPlatformClient.builder()
.platformUrl("https://platform.example.com")
.realmCode("bank-mobile")
.clientId("bank-mobile-backend")
.clientSecret("secret")
.build();

List<MiniAppInfo> catalog = client.getCatalog();

LaunchResult launch = client.launchMiniApp(
"credit-calculator",
UserContext.builder()
.externalUserId("user-123")
.email("user@mail.com")
.roles(List.of("MB_PREMIUM"))
.groups(List.of("vip-segment"))
.build()
);

11.2. SDK методы

SDK должен поддерживать:

HostToken getToken();

List<MiniAppInfo> getCatalog();

LaunchResult launchMiniApp(String miniAppCode, UserContext userContext);

void logoutUser(String externalUserId);

void trackEvent(String miniAppCode, String eventName, Map<String, Object> payload);

11.3. SDK требования

SDK должен:

- автоматически получать host service token;
- кэшировать host service token до истечения TTL;
- обновлять token при истечении;
- скрывать HTTP-запросы от разработчика host app;
- возвращать понятные ошибки;
- поддерживать timeout;
- поддерживать retry для безопасных запросов;
- логировать requestId/correlationId;
- не логировать clientSecret и токены.

  11.4. WebView Bridge

SDK или вспомогательный frontend-модуль должен поддерживать события между MiniApp и Host App.

Примеры событий:

{
"type": "MINIAPP_READY"
}

{
"type": "CLOSE_MINIAPP"
}

{
"type": "NAVIGATE_BACK"
}

{
"type": "ERROR",
"payload": {
"code": "AUTH_FAILED",
"message": "Authorization failed"
}
}

11.5. Observability

Нужно реализовать сбор технических логов, audit events и статистики.
11.6. Audit events

Писать события:

USER_CREATED
USER_ROLE_ASSIGNED
REALM_CREATED
REALM_UPDATED
REALM_DELETED
CLIENT_CREATED
CLIENT_SECRET_ROTATED
MINIAPP_CREATED
MINIAPP_CONNECTED_TO_REALM
MINIAPP_PUBLISHED
MINIAPP_STOPPED
MINIAPP_DELETED
ROLE_MAPPING_CREATED
LAUNCH_SUCCESS
LAUNCH_DENIED
SSO_EXCHANGE_SUCCESS
SSO_EXCHANGE_FAILED
SESSION_REVOKED

Audit event должен содержать:

id
timestamp
actorType
actorId
realmCode
action
resourceType
resourceId
status
ip
userAgent
metadata

11.7. Technical logs

Логировать:

- ошибки авторизации;
- ошибки launch;
- ошибки exchange;
- ошибки обращения к БД;
- ошибки SDK API;
- requestId;
- realmCode;
- miniAppCode.

Не логировать:

- password;
- clientSecret;
- accessToken;
- refreshToken;
- launchTicket;

  11.8. Metrics

Собирать метрики:

miniapp_launch_total
miniapp_launch_denied_total
sso_exchange_total
sso_exchange_failed_total
active_sessions_count
realm_count
published_miniapps_count
auth_token_issued_total

11.9. Statistics API

Реализовать endpoints:

GET /api/admin/statistics/overview
GET /api/admin/statistics/realms/{realmCode}
GET /api/admin/statistics/miniapps/{miniAppCode}
GET /api/admin/audit

12. ТЗ для разработчика основной бизнес-логики

Этот человек отвечает за все, что не относится напрямую к auth, SDK и frontend.
12.1. Realm Management

Реализовать:

- создание Realm;
- редактирование Realm;
- деактивация Realm;
- удаление Realm;
- проверка уникальности realmCode;
- статусы Realm.

Статусы:

ACTIVE
DISABLED
DELETED

12.2. Realm Clients

Реализовать:

- создание clientId/clientSecret;
- hash clientSecret;
- ротация clientSecret;
- блокировка client;
- scopes для client.

  12.3. Platform Users

Реализовать:

- CRUD пользователей платформы;
- назначение global roles;
- назначение realm roles;
- блокировка пользователей;
- проверка прав на выполнение операций.

  12.4. Realm Roles

Реализовать:

- создание Realm Role;
- редактирование Realm Role;
- удаление Realm Role;
- запрет удаления роли, если она используется в access policy.

  12.5. External Role Mapping

Реализовать:

- создание mapping;
- редактирование mapping;
- удаление mapping;
- получение списка mapping для Realm.

Дополнительно можно реализовать observed roles:

- сохранять неизвестные роли, пришедшие от host;
- показывать их в админке как UNMAPPED;
- не давать по ним доступ автоматически.

  12.6. MiniApp Catalog

Реализовать глобальный каталог miniapp:

- создание miniapp;
- редактирование miniapp;
- удаление miniapp;
- metadata;
- iconUrl;
- defaultEntryUrl;
- defaultBackendUrl.

  12.7. Realm MiniApps

Реализовать подключение miniapp к Realm:

- добавить miniapp в Realm;
- переопределить entryUrl;
- переопределить backendUrl;
- настроить status;
- настроить access policy;
- опубликовать;
- остановить;
- удалить из Realm.

  12.8. Runtime Catalog

Реализовать:

GET /api/realms/{realmCode}/miniapps/catalog

Возвращать только miniapp, которые:

- принадлежат Realm;
- имеют status PUBLISHED;
- не удалены;
- доступны текущему Realm Client.

  12.9. Launch Logic

Реализовать бизнес-логику launch:

1. Получить Realm.
2. Проверить Realm status.
3. Получить MiniApp.
4. Проверить MiniApp status.
5. Получить user context.
6. Применить external role mapping.
7. Получить Realm Roles пользователя.
8. Проверить access policy.
9. Создать launch ticket.
10. Вернуть launchUrl.
11. Записать audit/statistics.

12.10. Access Policy Evaluation

Реализовать сервис:

AccessDecision evaluate(
Realm realm,
RealmMiniApp miniApp,
UserLaunchContext userContext
);

Возможные ответы:

ALLOW
DENY

Причины DENY:

REALM_DISABLED
MINIAPP_NOT_FOUND
MINIAPP_NOT_PUBLISHED
USER_NOT_AUTHENTICATED
REQUIRED_ROLE_MISSING
POLICY_NOT_CONFIGURED

13. Критерии приемки
    13.1. Self-hosted запуск

Готово, если:

- сервис запускается через Docker/Docker Compose;
- root создается из env;
- пароль root хранится в hash;
- backend secret key обязателен;
- секреты не выводятся в логи;
- при повторном запуске root не пересоздается.

  13.2. Realm

Готово, если:

- root может создать Realm;
- при создании Realm создается clientId/clientSecret;
- Realm изолирует miniapp, роли, mapping и статистику;
- host service token работает только внутри своего Realm.

  13.3. MiniApp Management

Готово, если:

- можно создать miniapp;
- можно подключить miniapp к Realm;
- можно опубликовать miniapp;
- можно остановить miniapp;
- остановленный miniapp нельзя открыть;
- удаленный miniapp не отображается в каталоге.

  13.4. Role Mapping

Готово, если:

- внутри Realm можно создать Realm Roles;
- можно создать mapping externalRole -> realmRole;
- miniapp access policy использует Realm Roles;
- неизвестные host-роли не дают доступ автоматически.

  13.5. SSO

Готово, если:

- Host App получает host service token;
- Host App создает launch session;
- Platform выдает одноразовый launch ticket;
- MiniApp обменивает ticket на сессию;
- ticket нельзя использовать повторно;
- ticket истекает через короткое время;
- access token не передается в URL;
- при logout из Host App miniapp-сессии отзываются.

  13.6. SDK

Готово, если:

- SDK получает host service token;
- SDK получает каталог miniapp;
- SDK запускает miniapp;
- SDK возвращает launchUrl;
- SDK умеет logout пользователя;
- SDK скрывает HTTP API платформы;
- SDK не логирует секреты.

  13.7. Observability

Готово, если:

- пишется audit log;
- пишутся технические логи;
- есть requestId/correlationId;
- есть статистика запусков;
- есть статистика ошибок;
- можно посмотреть аудит в админке.

14. MVP-объем

Для первой версии достаточно реализовать:

1. Self-hosted запуск.
2. Root user bootstrap.
3. Admin login.
4. CRUD пользователей платформы.
5. CRUD Realm.
6. Realm client credentials.
7. CRUD Realm Roles.
8. CRUD External Role Mapping.
9. CRUD MiniApp.
10. Подключение MiniApp к Realm.
11. Publish / Stop MiniApp.
12. Runtime catalog.
13. Host service token.
14. Launch ticket.
15. SSO exchange.
16. Logout sessions.
17. Минимальный SDK.
18. Audit log.
19. Базовая статистика.

20. Итоговая формулировка проекта

Разрабатываем self-hosted платформу для управления miniapp-приложениями. Платформа строится вокруг концепции Realm — изолированного пространства host-приложения. В каждом Realm есть свои credentials, miniapp, роли, mapping внешних ролей, политики доступа, сессии и статистика.

Host-приложение интегрируется с платформой через SDK, используя realmCode, clientId и clientSecret. Для запуска miniapp host-приложение передает пользовательский контекст, платформа проверяет доступ через Role Mapping и Access Policy, после чего выдает короткоживущий одноразовый launch ticket. MiniApp обменивает ticket на свою сессию и открывается для пользователя без повторного логина.

Главное преимущество решения — новый miniapp можно добавить, настроить и опубликовать через админку без изменения кода host-приложения.
