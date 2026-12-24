#!/bin/bash
# Chạy MỘT LẦN khi volume PostgreSQL còn trống: mỗi service có DB và user riêng (database-per-service)
set -euo pipefail

create_database() {
  local service="$1" db="$2" user="$3" password="$4"
  if [ -z "$db" ] || [ -z "$user" ] || [ -z "$password" ]; then
    echo "init-db: thiếu tên DB, user hoặc mật khẩu của ${service}, bỏ qua"
    return
  fi
  echo "init-db: tạo ${db} cho ${service}"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
       -v db="$db" -v db_user="$user" -v db_password="$password" <<'EOSQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'db_user', :'db_password')
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = :'db_user')\gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'db', :'db_user')
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = :'db')\gexec
ALTER DATABASE :"db" OWNER TO :"db_user";
REVOKE ALL ON DATABASE :"db" FROM PUBLIC;
EOSQL
}

create_database identity     "${IDENTITY_DB_NAME:-}"     "${IDENTITY_DB_USERNAME:-}"     "${IDENTITY_DB_PASSWORD:-}"
create_database house        "${HOUSE_DB_NAME:-}"        "${HOUSE_DB_USERNAME:-}"        "${HOUSE_DB_PASSWORD:-}"
create_database contract     "${CONTRACT_DB_NAME:-}"     "${CONTRACT_DB_USERNAME:-}"     "${CONTRACT_DB_PASSWORD:-}"
create_database payment      "${PAYMENT_DB_NAME:-}"      "${PAYMENT_DB_USERNAME:-}"      "${PAYMENT_DB_PASSWORD:-}"
create_database notification "${NOTIFICATION_DB_NAME:-}" "${NOTIFICATION_DB_USERNAME:-}" "${NOTIFICATION_DB_PASSWORD:-}"