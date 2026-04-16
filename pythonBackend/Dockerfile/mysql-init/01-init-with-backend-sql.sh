#!/bin/sh
set -eu

APP_DB="${APP_MYSQL_DATABASE:-it_web_db}"
RESEARCHER_DB="${RESEARCHER_MYSQL_DATABASE:-it_web_researcher}"

mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE DATABASE IF NOT EXISTS \`${APP_DB}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS \`${RESEARCHER_DB}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
SQL

if [ -f /docker-entrypoint-initdb.d/sql/it_web_db.sql ]; then
  mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" "${APP_DB}" < /docker-entrypoint-initdb.d/sql/it_web_db.sql
fi

