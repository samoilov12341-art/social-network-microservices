# Social Network

Микросервисная социальная сеть с веб-интерфейсом на Vue 3 и backend на Java / Spring Boot. Сервисы разделены по предметным областям и взаимодействуют через API Gateway, Eureka и Kafka.

## Возможности

- Регистрация, аутентификация и работа с JWT-токенами.
- Управление пользовательскими аккаунтами.
- Публикации и работа с постами.
- Управление списком друзей.
- Личные диалоги.
- Сервис уведомлений и отправка email.
- Географические функции и интеграция с API HeadHunter.
- Хранение файлов в MinIO через S3 API.

## Архитектура

```mermaid
flowchart TB
    Browser[Браузер] --> Frontend[Frontend<br/>Vue 3 + Nginx]
    Frontend -->|/api| Gateway[Spring Cloud Gateway]
    Gateway <--> Eureka[Eureka Discovery Server]

    Gateway --> Auth[mc-auth]
    Gateway --> Account[mc-account]
    Gateway --> Post[mc-post]
    Gateway --> Friend[mc-friend]
    Gateway --> Dialog[mc-dialog]
    Gateway --> Geo[mc-geo]
    Gateway --> Notification[mc-notification]

    Auth --> PostgreSQL[(PostgreSQL)]
    Account --> PostgreSQL
    Post --> PostgreSQL
    Friend --> PostgreSQL
    Dialog --> PostgreSQL
    Notification --> PostgreSQL

    Auth --> Redis[(Redis)]
    Account --> Redis
    Post --> Redis
    Dialog --> Redis
    Geo --> Redis
    Notification --> Redis

    Auth <--> Kafka[(Kafka)]
    Account <--> Kafka
    Post <--> Kafka
    Friend <--> Kafka
    Dialog <--> Kafka
    Notification <--> Kafka

    Geo --> MinIO[(MinIO / S3)]
    Geo --> HH[HeadHunter API]

    Common[mc-common-lib<br/>общие DTO и Kafka events] -. используется backend-сервисами .-> Auth
```

`frontend` обращается к backend через Nginx по `/api/`; Nginx проксирует запросы в Gateway. Gateway использует Eureka для обнаружения backend-сервисов. Kafka используется для межсервисного обмена событиями. `mc-common-lib` содержит общие DTO и модели событий.

## Backend-сервисы

| Компонент | Назначение | Порт внутри Docker |
|---|---|---:|
| `eureka` | Реестр обнаружения сервисов | 8761 |
| `gateway` | Единая точка входа для API | 8765 |
| `mc-auth` | Аутентификация и JWT | 8082 |
| `mc-account` | Пользовательские аккаунты | 8081 |
| `mc-dialog` | Диалоги и сообщения | 8083 |
| `mc-friend` | Связи между пользователями и друзья | 8084 |
| `mc-geo` | Географические функции и интеграции | 8085 |
| `mc-notification` | Уведомления и email | 8086 |
| `mc-post` | Публикации | 8087 |
| `mc-common-lib` | Общая библиотека DTO и Kafka events | — |

## Технологии

**Backend:** Java 21, Spring Boot 3, Spring Security, Spring Data JPA / Hibernate, Spring Cloud Gateway, Eureka, Gradle.

**Хранение и обмен данными:** PostgreSQL 17, Redis 7, Apache Kafka 4, MinIO (S3 API).

**Frontend:** Vue 3, Vuex, Vue Router, Axios, Vuelidate, TipTap.

**Инфраструктура:** Docker, Docker Compose, Nginx.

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
├── docker-compose.yml
├── setup-env.sh
├── .gitignore
└── README.md
```

## Требования

Для запуска через Docker Compose:

- Docker Engine / Docker Desktop с поддержкой `docker compose` (Compose v2).
- Bash и OpenSSL для запуска `setup-env.sh` (Linux, macOS или WSL).
- JDK 21 для сборки backend JAR-файлов.

Node.js для локальной сборки frontend на хосте не требуется: Dockerfile frontend использует Node.js внутри build stage.

## Настройка окружения

В репозитории намеренно нет файлов `.env` и реальных секретов. Их нужно создать на своей машине перед запуском. Для этого предусмотрен интерактивный скрипт, который создаёт сразу все семь файлов конфигурации.

Из корня репозитория выполните:

```bash
bash ./setup-env.sh
```

Скрипт:

1. Запросит имя пользователя PostgreSQL и пароль (пароль можно сгенерировать автоматически).
2. Сгенерирует отдельный JWT secret.
3. Запросит значения SMTP для отправки email. Если оставить учётные данные пустыми, отправка email не будет настроена.
4. Запросит URL frontend и публичный URL файлового хранилища.
5. Запросит параметры MinIO и S3-пользователя; секреты можно сгенерировать автоматически.
6. Создаст `.env` в каталогах `mc-account`, `mc-auth`, `mc-dialog`, `mc-friend`, `mc-geo`, `mc-notification` и `mc-post`.

Внутренние адреса сервисов (`postgres`, `redis`, `kafka`, `eureka`, `minio`) и порты для Docker-сети будут установлены автоматически. PostgreSQL использует пользователя и пароль из `backend/mc-auth/.env`; тот же пароль будет записан в настройки всех сервисов, которым нужна база.

Скрипт не перезаписывает существующие `.env`. Если файлы уже созданы, сначала сохраните их копию. Чтобы полностью пересоздать конфигурацию, удалите существующие `.env` вручную и запустите скрипт повторно.

Все `.env` исключены из Git через корневой `.gitignore`. Не добавляйте их в репозиторий и не публикуйте секреты.

### JWT expiration

Скрипт предлагает значения `900000` для access token и `604800000` для refresh token. Эти примеры предполагают, что приложение интерпретирует время жизни в миллисекундах. Перед использованием проверьте единицы измерения в реализации JWT в `mc-auth`; при необходимости укажите свои значения во время запуска скрипта или измените `JWT_ACCESS_EXP` и `JWT_REFRESH_EXP` в `backend/mc-auth/.env`.

### SMTP

По умолчанию скрипт предлагает `smtp.gmail.com:587`. Для отправки писем укажите SMTP-логин, пароль приложения (если провайдер его требует) и адрес отправителя. Настройки сохраняются в `backend/mc-notification/.env`.

### MinIO

Скрипт создаёт root-учётные данные MinIO и отдельные S3-учётные данные приложения. Сервис `minio-init` при запуске создаёт bucket `socialnetwork-backet`, S3-пользователя и назначает ему политику `readwrite`. Учётные данные MinIO Console находятся в `backend/mc-geo/.env`.

## Сборка и запуск

### 1. Создать конфигурационные файлы

```bash
bash ./setup-env.sh
```

### 2. Собрать JAR-файлы backend

Dockerfile backend-сервисов ожидают готовые JAR-файлы в `build/libs`. Выполните из корня репозитория:

```bash
for service in eureka gateway mc-account mc-auth mc-dialog mc-friend mc-geo mc-notification mc-post; do
  echo "===== Building $service ====="
  (cd "backend/$service" && bash ./gradlew bootJar) || exit 1
done
```

`mc-common-lib` подключается к сервисам через Gradle composite build и отдельно как исполняемое приложение не запускается.

### 3. Проверить Compose-конфигурацию

```bash
docker compose config --quiet
```

Если команда завершилась без ошибок, конфигурация Compose разобрана успешно.

### 4. Запустить приложение

```bash
docker compose up -d --build
```

Первый запуск может занять время: Docker загрузит инфраструктурные образы, соберёт frontend и backend, затем поднимет сервисы. PostgreSQL при первом создании пустого volume выполнит SQL-скрипт из `frontend/docker_inf/init` и создаст базы:

- `auth_db`
- `account_db`
- `friend_db`
- `geo_db`
- `post_db`
- `dialog_db`
- `notification_db`

SQL-инициализация выполняется только для нового пустого PostgreSQL volume. При повторном запуске существующего volume скрипт повторно не выполняется.

## Адреса после запуска

| Компонент | Адрес |
|---|---|
| Vue frontend | http://localhost:8080 |
| API Gateway | http://localhost:8765 |
| Eureka Dashboard | http://localhost:8761 |
| MinIO Console | http://localhost:9001 |

PostgreSQL, Redis, Kafka и внутренние backend-порты доступны внутри Docker-сети и не публикуются на хост.

## Полезные команды Docker Compose

Посмотреть состояние контейнеров:

```bash
docker compose ps
```

Посмотреть логи всех сервисов:

```bash
docker compose logs -f
```

Посмотреть логи одного сервиса:

```bash
docker compose logs -f mc-auth
```

Остановить и удалить контейнеры и созданную Compose-сеть, сохранив данные в volumes:

```bash
docker compose down
```

**Внимание:** `docker compose down -v` дополнительно удаляет volumes PostgreSQL и MinIO вместе с хранящимися там данными. Не используйте эту команду, если данные нужно сохранить.

## Примечания

- `docker-compose.yml` использует два внутренних Docker bridge network: `backend-network` и `frontend-network`.
- PostgreSQL и MinIO используют именованные volumes, поэтому данные сохраняются между обычными перезапусками Compose.
- Для доступа к файловому хранилищу frontend использует Nginx location `/storage/`; публичный адрес по умолчанию — `http://localhost:8080/storage/`.
- Значения и секреты в локальных `.env` можно менять под свою среду. После изменения конфигурации пересоздайте соответствующие контейнеры командой `docker compose up -d`.
