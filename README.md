# Social Network — микросервисная социальная сеть

Микросервисное веб-приложение социальной сети с frontend на Vue 3 и backend на Java 21 / Spring Boot 3. Backend разделён на сервисы по предметным областям. Для маршрутизации запросов используются Spring Cloud Gateway и Eureka, для асинхронного обмена событиями — Apache Kafka.

## Скриншоты приложения

### Регистрация

Регистрация представлена несколькими последовательными экранами.

<p align="center">
  <img src="docs/screenshots/Registration_1.PNG" alt="Регистрация — шаг 1" width="32%" />
  <img src="docs/screenshots/Registration_2.PNG" alt="Регистрация — шаг 2" width="32%" />
  <img src="docs/screenshots/Registration_3.PNG" alt="Регистрация — шаг 3" width="32%" />
</p>

### Основные разделы

**Публикации**

<p align="center">
  <img src="docs/screenshots/Posts.PNG" alt="Лента публикаций" width="90%" />
</p>

**Профиль пользователя**

<p align="center">
  <img src="docs/screenshots/Profile.PNG" alt="Профиль пользователя" width="90%" />
</p>

**Друзья**

<p align="center">
  <img src="docs/screenshots/Friends.PNG" alt="Список друзей" width="90%" />
</p>

**Диалоги**

<p align="center">
  <img src="docs/screenshots/Dialogs.PNG" alt="Личные диалоги" width="90%" />
</p>

## Возможности

- Регистрация, вход, подтверждение email и восстановление доступа.
- Аутентификация на основе JWT с access- и refresh-токенами.
- Управление пользовательскими аккаунтами и профилями.
- Публикации и работа с лентой.
- Поиск пользователей и управление дружескими связями.
- Личные диалоги и обмен сообщениями в реальном времени через WebSocket.
- Уведомления в реальном времени через Server-Sent Events (SSE), а также email-уведомления.
- Географические функции и получение справочных данных из API HeadHunter.
- Загрузка и хранение изображений и файлов в MinIO через S3 API.

## Архитектура

Приложение состоит из frontend, API Gateway, сервисов бизнес-логики и инфраструктурных компонентов.

```mermaid
flowchart TB
    Browser[Браузер] --> Frontend[Vue 3 frontend / Nginx]
    Frontend -->|/api| Gateway[Spring Cloud Gateway]
    Gateway <--> Eureka[Eureka Discovery Server]

    Gateway --> Auth[mc-auth]
    Gateway --> Account[mc-account]
    Gateway --> Friend[mc-friend]
    Gateway --> Post[mc-post]
    Gateway --> Dialog[mc-dialog]
    Gateway --> Notification[mc-notification]
    Gateway --> Geo[mc-geo]

    Auth --> AuthDB[(PostgreSQL)]
    Account --> AccountDB[(PostgreSQL)]
    Friend --> FriendDB[(PostgreSQL)]
    Post --> PostDB[(PostgreSQL)]
    Dialog --> DialogDB[(PostgreSQL)]
    Notification --> NotificationDB[(PostgreSQL)]

    Auth --> Redis[(Redis)]
    Dialog --> Redis
    Geo --> Redis

    Auth <--> Kafka[(Apache Kafka)]
    Account <--> Kafka
    Friend <--> Kafka
    Post <--> Kafka
    Dialog <--> Kafka
    Notification <--> Kafka

    Geo --> MinIO[MinIO / S3 API]
    Geo --> HH[HeadHunter API]

    Common[mc-common-lib: общие DTO и модели событий] -.-> Auth
    Common -.-> Account
    Common -.-> Dialog
    Common -.-> Friend
    Common -.-> Geo
    Common -.-> Notification
    Common -.-> Post
```

Frontend обращается к backend через Nginx по `/api/`; Nginx проксирует запросы в Gateway. Gateway использует Eureka для обнаружения сервисов и маршрутизирует запросы к нужному микросервису. Вызовы между сервисами выполняются синхронно через OpenFeign или асинхронно через Kafka.

`mc-common-lib` — общая Gradle-библиотека с DTO и моделями событий. Она подключается к сервисам через Gradle composite build и не запускается как отдельное приложение.

### Backend-сервисы

| Сервис | Назначение | Порт внутри Docker |
|---|---|---:|
| `eureka` | Реестр обнаружения микросервисов | 8761 |
| `gateway` | Единая точка входа, маршрутизация запросов | 8765 |
| `mc-auth` | Регистрация, вход, JWT, подтверждение email и восстановление доступа | 8082 |
| `mc-account` | Пользовательские аккаунты и профили | 8081 |
| `mc-dialog` | Личные диалоги и WebSocket-соединения | 8083 |
| `mc-friend` | Дружеские связи и связанные операции | 8084 |
| `mc-geo` | Географические функции и файловое хранилище | 8085 |
| `mc-notification` | Уведомления, SSE-подписки и email | 8086 |
| `mc-post` | Публикации и операции с лентой | 8087 |
| `mc-common-lib` | Общие DTO и модели Kafka-событий | — |

### Взаимодействие сервисов

**Синхронные HTTP-вызовы.** Для межсервисных запросов используются Spring Cloud OpenFeign и Spring Cloud LoadBalancer. Клиенты обращаются к сервисам по их именам, зарегистрированным в Eureka. Для передачи контекста авторизации используются `Authorization`-заголовки: в части сервисов они передаются явно через `@RequestHeader`, а в `mc-dialog`, `mc-friend` и `mc-post` дополнительно реализованы Feign `RequestInterceptor`, которые переносят JWT из текущего запроса или `SecurityContext`.

**Асинхронные события.** Apache Kafka используется сервисами `mc-auth`, `mc-account`, `mc-dialog`, `mc-friend`, `mc-post` и `mc-notification`. Сервисы публикуют и обрабатывают события, чтобы обмениваться данными без необходимости выполнять каждый сценарий как последовательность синхронных HTTP-вызовов.

**Обмен данными в реальном времени.** Для личных сообщений в `mc-dialog` реализован WebSocket на базе Spring WebSocket и собственного `TextWebSocketHandler`. Для потока уведомлений в `mc-notification` используется Spring MVC `SseEmitter`; frontend подписывается на поток с помощью `@microsoft/fetch-event-source`.

## Безопасность и аутентификация

- `mc-auth` отвечает за регистрацию, вход, выпуск и проверку JWT.
- Пароли хешируются с помощью `BCryptPasswordEncoder`.
- Access- и refresh-токены подписываются HMAC-ключом с использованием JJWT.
- Refresh-токены, blacklist access-токенов, CAPTCHA и временные токены восстановления хранятся в Redis.
- Остальные backend-сервисы используют Spring Security и собственные JWT-фильтры. Для проверки access-токена они обращаются к `mc-auth` через OpenFeign; после проверки идентификатор пользователя помещается в `SecurityContext`.
- WebSocket handshake в `mc-dialog` также проверяет JWT, полученный из cookie `jwt`.

Значения `JWT_ACCESS_EXP` и `JWT_REFRESH_EXP` задаются в секундах: реализация `mc-auth` переводит их в миллисекунды при расчёте времени истечения токена.

## Технологический стек

### Backend

| Технология | Применение |
|---|---|
| Java 21 | Язык и runtime backend-сервисов |
| Spring Boot 3.2.x | Основа приложений и автоконфигурация |
| Spring Cloud 2023.0.x | Компоненты Gateway, Eureka, OpenFeign и балансировка нагрузки |
| Spring Web MVC | REST API бизнес-сервисов |
| Spring Security | Фильтры безопасности и защита API |
| JJWT | Создание и проверка JWT в `mc-auth` |
| Spring Data JPA / Hibernate | ORM и работа с реляционными данными |
| Liquibase | Миграции схем баз данных |
| Spring Cloud Gateway | API Gateway и маршрутизация запросов |
| Netflix Eureka | Service Discovery и регистрация сервисов |
| Spring Cloud OpenFeign | Декларативные межсервисные HTTP-клиенты |
| Spring Cloud LoadBalancer | Выбор экземпляра сервиса при балансировке запросов |
| Spring for Apache Kafka | Kafka producers и consumers |
| Spring Data Redis / Lettuce | Работа с Redis в сервисах, где подключён Redis starter |
| Spring Cache, Caffeine | Кэширование; в `mc-geo` используется Redis-backed cache и Caffeine |
| Spring WebSocket | Двусторонний обмен сообщениями в `mc-dialog` |
| Spring MVC SseEmitter | Server-Sent Events для уведомлений в `mc-notification` |
| AWS SDK for Java 2.x (S3) | Работа с объектным хранилищем MinIO по S3 API |
| Thumbnailator | Обработка и уменьшение изображений перед загрузкой |
| Springdoc OpenAPI | Документация REST API |
| OpenAPI Generator | Генерация общих DTO-моделей в `mc-common-lib` |
| Spring Boot Actuator, Micrometer | Health/info и метрики; Prometheus registry подключён в отдельных сервисах |
| Lombok | Сокращение шаблонного Java-кода |

### Frontend

| Технология / библиотека | Применение |
|---|---|
| Vue.js 3 | Компонентный frontend |
| Vuex 4 | Управление состоянием приложения |
| Vue Router 4 | Маршрутизация страниц |
| Axios | HTTP-запросы к backend API |
| Vuelidate | Валидация форм |
| TipTap / ProseMirror | Редактор пользовательского содержимого |
| `@microsoft/fetch-event-source` | Подключение к SSE-потоку уведомлений |
| Day.js, Moment.js | Работа с датами и временем |
| Vue Datepicker, Vue Select | Элементы форм и выбора значений |
| Emoji Picker, Toastify, v-tooltip | UI-компоненты и обратная связь пользователю |
| vue3-virtual-scroll-list | Виртуализация длинных списков |
| Stylus | Стилизация |
| Vue CLI, Webpack 5, Babel | Сборка frontend |

### Хранение данных и инфраструктура

- **PostgreSQL 17** — основные реляционные данные сервисов авторизации, аккаунтов, друзей, публикаций, диалогов и уведомлений.
- **Redis 7** — хранение токенов и временных данных в `mc-auth`, кэширование в `mc-dialog` и `mc-geo`.
- **Apache Kafka 4** — асинхронный обмен событиями между backend-сервисами.
- **MinIO** — S3-совместимое объектное хранилище файлов и изображений.
- **Docker и Docker Compose** — контейнеризация и запуск всего приложения.
- **Nginx** — раздача собранного frontend и reverse proxy к API Gateway и файловому хранилищу.

### Тестирование и контроль качества

В Gradle-модулях подключены JUnit 5 и Spring Boot Test; для Kafka предусмотрен Spring Kafka Test. В `mc-account` также используются Spring Security Test и Testcontainers (JUnit Jupiter, PostgreSQL). JaCoCo настроен в отдельных сервисах для формирования отчётов о покрытии, Checkstyle — в `mc-auth` и `mc-geo`.

## Структура репозитория

```text
social-network/
├── backend/
│   ├── eureka/
│   ├── gateway/
│   ├── mc-account/
│   ├── mc-auth/
│   ├── mc-common-lib/
│   ├── mc-dialog/
│   ├── mc-friend/
│   ├── mc-geo/
│   ├── mc-notification/
│   └── mc-post/
├── frontend/
│   ├── docker_inf/init/
│   ├── frontnginx/
│   └── src/
├── docs/
│   └── screenshots/
├── docker-compose.yml
├── setup-env.sh
├── .gitignore
└── README.md
```

## Требования

Для запуска через Docker Compose:

- Docker Engine или Docker Desktop с поддержкой Docker Compose v2.
- Bash и OpenSSL для `setup-env.sh` (Linux, macOS или WSL).
- JDK 21 для сборки backend JAR-файлов.

Node.js на хостовой машине для Docker-сборки frontend не требуется: Dockerfile frontend использует Node.js внутри build stage.

## Настройка окружения

Файлы `.env` и реальные секреты в репозитории не хранятся. Перед запуском создай локальные конфигурационные файлы:

```bash
bash ./setup-env.sh
```

Скрипт интерактивно запрашивает параметры PostgreSQL, JWT, SMTP и MinIO/S3, после чего создаёт семь `.env`-файлов для backend-сервисов. Внутренние адреса сервисов и порты Docker-сети задаются автоматически.

Все `.env` исключены из Git через корневой `.gitignore`. Не добавляй локальные секреты в репозиторий.

### SMTP

Для отправки email укажи действующие SMTP-параметры: `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` и `MAIL_FROM`. Если SMTP не настроен, отправка email-функций не будет работать.

### MinIO

При запуске `minio-init` создаётся bucket `socialnetwork-backet`, отдельный S3-пользователь и назначается политика `readwrite`. Root-учётные данные MinIO и S3-учётные данные приложения находятся в локальном `backend/mc-geo/.env`.

## Сборка и запуск

Выполняй команды из корня репозитория.

### 1. Создать локальные `.env`

```bash
bash ./setup-env.sh
```

### 2. Собрать backend JAR-файлы

Dockerfile backend-сервисов ожидают готовые JAR-файлы в `build/libs`. Собери приложения:

```bash
for service in eureka gateway mc-account mc-auth mc-dialog mc-friend mc-geo mc-notification mc-post; do
  echo "===== Building $service ====="
  (cd "backend/$service" && bash ./gradlew bootJar) || exit 1
done
```

`mc-common-lib` подключается к сервисам через Gradle composite build и отдельно как исполняемое приложение не запускается.

### 3. Проверить конфигурацию Compose

```bash
docker compose config --quiet
```

### 4. Запустить приложение

```bash
docker compose up -d --build
```

При первом запуске Docker загрузит необходимые образы, соберёт frontend и запустит инфраструктурные и backend-контейнеры. PostgreSQL при создании нового пустого volume выполнит SQL-инициализацию из `frontend/docker_inf/init`. Этот скрипт создаёт базы данных для сервисов; инициализация не выполняется повторно для уже существующего volume.

## Адреса после запуска

| Компонент | Адрес |
|---|---|
| Frontend | http://localhost:8080 |
| API Gateway | http://localhost:8765 |
| Eureka Dashboard | http://localhost:8761 |
| MinIO Console | http://localhost:9001 |

PostgreSQL, Redis, Kafka и внутренние порты backend-сервисов доступны внутри Docker-сети и не публикуются на хост.

## Полезные команды Docker Compose

Состояние контейнеров:

```bash
docker compose ps
```

Логи всех сервисов:

```bash
docker compose logs -f
```

Логи отдельного сервиса:

```bash
docker compose logs -f mc-auth
```

Остановить контейнеры и Compose-сеть, сохранив данные в volumes:

```bash
docker compose down
```

> `docker compose down -v` дополнительно удаляет именованные volumes PostgreSQL и MinIO вместе с хранящимися данными. Не используй эту команду, если данные нужно сохранить.

## Мой вклад в проект

Проект разрабатывался командой. Я отвечал за значительную часть backend-разработки (ориентировочно 60–70% backend-части). Основные зоны моей ответственности — `mc-auth`, `mc-dialog`, `gateway` и `eureka`. Также занимался интеграцией frontend с backend, устранением несоответствий API-контрактов и решением интеграционных проблем. Frontend был предоставлен в рамках проекта; моя работа с ним была связана прежде всего с интеграцией и исправлением проблем взаимодействия с backend.

## Примечания

- `docker-compose.yml` использует внутренние Docker bridge networks `backend-network` и `frontend-network`.
- PostgreSQL и MinIO используют именованные volumes для сохранения данных между обычными перезапусками Compose.
- Frontend обращается к API через Nginx location `/api/`; запросы далее направляются в Gateway.
- Файловое хранилище доступно frontend через Nginx location `/storage/`.
- Для геосервиса в Gradle указан runtime-драйвер H2; в его предоставленном `application.yaml` нет PostgreSQL `datasource`-настроек, поэтому `mc-geo` не показан как PostgreSQL-клиент в архитектурной схеме.
