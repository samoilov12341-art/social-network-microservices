#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"

SERVICES=(mc-account mc-auth mc-dialog mc-friend mc-geo mc-notification mc-post)

fail() {
  printf 'ERROR: %s\n' "$1" >&2
  exit 1
}

prompt_default() {
  local label="$1" default_value="$2" answer
  read -r -p "$label [$default_value]: " answer
  # Remove a possible carriage return from input pasted through a Windows terminal.
  answer="${answer//$'\r'/}"
  REPLY="${answer:-$default_value}"
}

prompt_secret_or_generate() {
  local label="$1" answer
  read -r -s -p "$label (Enter — generate securely): " answer
  printf '\n' >&2
  answer="${answer//$'\r'/}"
  if [[ -z "$answer" ]]; then
    REPLY="$(openssl rand -hex 24)"
    printf '  Generated automatically.\n' >&2
  else
    REPLY="$answer"
  fi
}

validate_value() {
  local label="$1" value="$2"
  # Keep dotenv values portable across Docker Compose versions: no whitespace,
  # quotes, comments, dollar signs or equals signs in user-entered values.
  [[ "$value" =~ ^[A-Za-z0-9._:/@+-]*$ ]] || fail "$label contains unsupported characters. Use letters, digits, dot, underscore, colon, slash, at-sign, plus or hyphen."
}

write_env() {
  local file="$1"
  shift
  printf '%s\n' "$@" > "$file"
  chmod 600 "$file" 2>/dev/null || true
}

[[ -f .gitignore ]] || fail 'Run this script from the root of the social-network repository.'
grep -Fxq '.env' .gitignore || fail 'The root .gitignore must contain a line: .env'
grep -Fxq '.env.*' .gitignore || fail 'The root .gitignore must contain a line: .env.*'
command -v openssl >/dev/null 2>&1 || fail 'OpenSSL is required to generate secure secrets. Install it and run this script again.'

for service in "${SERVICES[@]}"; do
  [[ -d "backend/$service" ]] || fail "Directory backend/$service was not found. Run the script from the repository root."
done

existing=()
for service in "${SERVICES[@]}"; do
  [[ ! -e "backend/$service/.env" ]] || existing+=("backend/$service/.env")
done
if ((${#existing[@]} > 0)); then
  printf 'These environment files already exist; nothing has been changed:\n' >&2
  printf '  %s\n' "${existing[@]}" >&2
  printf '\nTo recreate them, back them up and remove them manually, then run this script again.\n' >&2
  exit 1
fi

printf '\nSocial Network — local environment setup\n'
printf 'The script will create 7 local .env files. They are excluded from Git by the root .gitignore.\n'
printf 'Secrets are generated locally; they are not sent anywhere.\n\n'

prompt_default 'PostgreSQL username' 'app_user'
DB_USERNAME="$REPLY"
if [[ ! "$DB_USERNAME" =~ ^[A-Za-z_][A-Za-z0-9_]*$ ]]; then
  printf 'Received PostgreSQL username: %q\n' "$DB_USERNAME" >&2
  fail 'PostgreSQL username must start with a letter or underscore and contain only letters, digits or underscores.'
fi

prompt_secret_or_generate 'PostgreSQL password'
DB_PASSWORD="$REPLY"
validate_value 'PostgreSQL password' "$DB_PASSWORD"

prompt_default 'Frontend URL (used by backend services)' 'http://localhost:8080'
FRONTEND_URL="$REPLY"
validate_value 'Frontend URL' "$FRONTEND_URL"

prompt_default 'HH API URL' 'https://api.hh.ru'
HH_API_URL="$REPLY"
validate_value 'HH API URL' "$HH_API_URL"

prompt_default 'S3 public URL (browser access through Nginx)' 'http://localhost:8080/storage/'
S3_PUBLIC_URL="$REPLY"
validate_value 'S3 public URL' "$S3_PUBLIC_URL"

prompt_default 'SMTP host (email notifications)' 'smtp.gmail.com'
MAIL_HOST="$REPLY"
validate_value 'SMTP host' "$MAIL_HOST"

prompt_default 'SMTP port' '587'
MAIL_PORT="$REPLY"
[[ "$MAIL_PORT" =~ ^[0-9]+$ ]] || fail 'SMTP port must be numeric.'

prompt_default 'SMTP username (leave empty if email is not configured)' ''
MAIL_USERNAME="$REPLY"
validate_value 'SMTP username' "$MAIL_USERNAME"

read -r -s -p 'SMTP password / app password (Enter — leave empty): ' MAIL_PASSWORD
printf '\n' >&2
MAIL_PASSWORD="${MAIL_PASSWORD//$'\r'/}"
validate_value 'SMTP password' "$MAIL_PASSWORD"

prompt_default 'From email address (leave empty if email is not configured)' "$MAIL_USERNAME"
MAIL_FROM="$REPLY"
validate_value 'From email address' "$MAIL_FROM"

prompt_default 'JWT access-token expiration value [example assumes milliseconds]' '900000'
JWT_ACCESS_EXP="$REPLY"
[[ "$JWT_ACCESS_EXP" =~ ^[0-9]+$ ]] || fail 'JWT access-token expiration must be numeric.'

prompt_default 'JWT refresh-token expiration value [example assumes milliseconds]' '604800000'
JWT_REFRESH_EXP="$REPLY"
[[ "$JWT_REFRESH_EXP" =~ ^[0-9]+$ ]] || fail 'JWT refresh-token expiration must be numeric.'

JWT_SECRET="$(openssl rand -hex 32)"

prompt_default 'MinIO root username' 'minioadmin'
MINIO_ROOT_USER="$REPLY"
validate_value 'MinIO root username' "$MINIO_ROOT_USER"

prompt_secret_or_generate 'MinIO root password'
MINIO_ROOT_PASSWORD="$REPLY"
validate_value 'MinIO root password' "$MINIO_ROOT_PASSWORD"

prompt_default 'S3 application access key' 'socialnetwork-app'
S3_ACCESS_KEY_ID="$REPLY"
validate_value 'S3 application access key' "$S3_ACCESS_KEY_ID"

prompt_secret_or_generate 'S3 application secret key'
S3_SECRET_KEY="$REPLY"
validate_value 'S3 application secret key' "$S3_SECRET_KEY"

S3_REGION='us-east-1'
S3_ENDPOINT='http://minio:9000'
S3_BUCKET_NAME='socialnetwork-backet'
REDIS_HOST='redis'
REDIS_URL='redis'
REDIS_PORT='6379'
REDIS_PASSWORD=''
KAFKA_BOOTSTRAP_SERVERS='kafka:9092'
EUREKA_URL='http://eureka:8761/eureka'

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

write_env "$TMP_DIR/mc-account.env" \
  "DB_URL=jdbc:postgresql://postgres:5432/account_db" \
  "DB_USERNAME=$DB_USERNAME" \
  "DB_PASSWORD=$DB_PASSWORD" \
  "REDIS_HOST=$REDIS_HOST" \
  "REDIS_PORT=$REDIS_PORT" \
  "REDIS_PASSWORD=$REDIS_PASSWORD" \
  "KAFKA_BOOTSTRAP_SERVERS=$KAFKA_BOOTSTRAP_SERVERS" \
  "EUREKA_URL=$EUREKA_URL" \
  'SERVER_PORT=8081' \
  "FRONTEND_URL=$FRONTEND_URL"

# PostgreSQL also reads POSTGRES_USER/POSTGRES_PASSWORD from this file.
# The extra variables are harmless to the Spring Boot application.
write_env "$TMP_DIR/mc-auth.env" \
  "POSTGRES_USER=$DB_USERNAME" \
  "POSTGRES_PASSWORD=$DB_PASSWORD" \
  'DB_URL=jdbc:postgresql://postgres:5432/auth_db' \
  "DB_USERNAME=$DB_USERNAME" \
  "DB_PASSWORD=$DB_PASSWORD" \
  "REDIS_HOST=$REDIS_HOST" \
  "REDIS_PORT=$REDIS_PORT" \
  "REDIS_PASSWORD=$REDIS_PASSWORD" \
  "KAFKA_BOOTSTRAP_SERVERS=$KAFKA_BOOTSTRAP_SERVERS" \
  "JWT_SECRET=$JWT_SECRET" \
  "JWT_ACCESS_EXP=$JWT_ACCESS_EXP" \
  "JWT_REFRESH_EXP=$JWT_REFRESH_EXP" \
  "EUREKA_URL=$EUREKA_URL" \
  'SERVER_PORT=8082' \
  "FRONTEND_URL=$FRONTEND_URL"

write_env "$TMP_DIR/mc-dialog.env" \
  'DB_URL=jdbc:postgresql://postgres:5432/dialog_db' \
  "DB_USERNAME=$DB_USERNAME" \
  "DB_PASSWORD=$DB_PASSWORD" \
  "REDIS_HOST=$REDIS_HOST" \
  "REDIS_PORT=$REDIS_PORT" \
  "REDIS_PASSWORD=$REDIS_PASSWORD" \
  "KAFKA_BOOTSTRAP_SERVERS=$KAFKA_BOOTSTRAP_SERVERS" \
  "EUREKA_URL=$EUREKA_URL" \
  'SERVER_PORT=8083'

write_env "$TMP_DIR/mc-friend.env" \
  'DB_URL=jdbc:postgresql://postgres:5432/friend_db' \
  "DB_USERNAME=$DB_USERNAME" \
  "DB_PASSWORD=$DB_PASSWORD" \
  "KAFKA_BOOTSTRAP_SERVERS=$KAFKA_BOOTSTRAP_SERVERS" \
  "EUREKA_URL=$EUREKA_URL" \
  'SERVER_PORT=8084' \
  "FRONTEND_URL=$FRONTEND_URL"

write_env "$TMP_DIR/mc-geo.env" \
  'SERVER_PORT=8085' \
  "REDIS_URL=$REDIS_URL" \
  "REDIS_PORT=$REDIS_PORT" \
  "EUREKA_URL=$EUREKA_URL" \
  "S3_REGION=$S3_REGION" \
  "S3_ENDPOINT=$S3_ENDPOINT" \
  "S3_PUBLIC_URL=$S3_PUBLIC_URL" \
  "S3_BUCKET_NAME=$S3_BUCKET_NAME" \
  "S3_ACCESS_KEY_ID=$S3_ACCESS_KEY_ID" \
  "S3_SECRET_KEY=$S3_SECRET_KEY" \
  "HH_API_URL=$HH_API_URL" \
  "MINIO_ROOT_USER=$MINIO_ROOT_USER" \
  "MINIO_ROOT_PASSWORD=$MINIO_ROOT_PASSWORD"

write_env "$TMP_DIR/mc-notification.env" \
  'SERVER_PORT=8086' \
  "REDIS_HOST=$REDIS_HOST" \
  "REDIS_PORT=$REDIS_PORT" \
  "REDIS_PASSWORD=$REDIS_PASSWORD" \
  'DB_URL=jdbc:postgresql://postgres:5432/notification_db' \
  "DB_USERNAME=$DB_USERNAME" \
  "DB_PASSWORD=$DB_PASSWORD" \
  "KAFKA_BOOTSTRAP_SERVERS=$KAFKA_BOOTSTRAP_SERVERS" \
  "EUREKA_URL=$EUREKA_URL" \
  "MAIL_HOST=$MAIL_HOST" \
  "MAIL_PORT=$MAIL_PORT" \
  "MAIL_USERNAME=$MAIL_USERNAME" \
  "MAIL_PASSWORD=$MAIL_PASSWORD" \
  "MAIL_FROM=$MAIL_FROM"

write_env "$TMP_DIR/mc-post.env" \
  'DB_URL=jdbc:postgresql://postgres:5432/post_db' \
  "DB_USERNAME=$DB_USERNAME" \
  "DB_PASSWORD=$DB_PASSWORD" \
  "REDIS_HOST=$REDIS_HOST" \
  "REDIS_PORT=$REDIS_PORT" \
  "REDIS_PASSWORD=$REDIS_PASSWORD" \
  "KAFKA_BOOTSTRAP_SERVERS=$KAFKA_BOOTSTRAP_SERVERS" \
  "EUREKA_URL=$EUREKA_URL" \
  'SERVER_PORT=8087'

for service in "${SERVICES[@]}"; do
  mv "$TMP_DIR/$service.env" "backend/$service/.env"
done

printf '\nCreated local environment files:\n'
for service in "${SERVICES[@]}"; do
  printf '  backend/%s/.env\n' "$service"
done

printf '\nConfiguration summary:\n'
printf '  PostgreSQL user: %s\n' "$DB_USERNAME"
printf '  PostgreSQL databases: auth_db, account_db, dialog_db, friend_db, geo_db, notification_db, post_db\n'
printf '  Frontend URL: %s\n' "$FRONTEND_URL"
printf '  MinIO console: http://localhost:9001 (credentials are in backend/mc-geo/.env)\n'
if [[ -z "$MAIL_USERNAME" || -z "$MAIL_PASSWORD" ]]; then
  printf '  SMTP: not fully configured; email notifications may not be sent until MAIL_USERNAME/MAIL_PASSWORD/MAIL_FROM are set.\n'
else
  printf '  SMTP: credentials provided for %s\n' "$MAIL_USERNAME"
fi

printf '\nDone. The .env files are local and ignored by Git.\n'
printf 'Next: build backend JAR files, then run: docker compose up -d --build\n'
