#!/usr/bin/env bash
set -euo pipefail
nhom09_project_dir="$(cd -- "$(dirname -- "$0")" && pwd)"
cd "$nhom09_project_dir"
if ! command -v java >/dev/null 2>&1; then
  echo "Cần cài JDK 21 trước khi chạy."
  exit 1
fi
if ! docker info >/dev/null 2>&1; then
  echo "Hãy mở Docker Desktop, đợi Docker chạy rồi mở lại file này."
  exit 1
fi
docker compose -p nhom09-seminar up -d --wait
docker compose -p nhom09-seminar exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --default-character-set=utf8mb4 -uroot' <<'SQL'
CREATE DATABASE IF NOT EXISTS nhom09_upgrade_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON nhom09_upgrade_demo.* TO 'nhom09'@'%';
SQL
if [ -f "../Nhom09_Upgrade_Demo.jar" ]; then
  java -jar "../Nhom09_Upgrade_Demo.jar" --spring.profiles.active=seminar,upgrade
elif [ -f "target/web-1.0.0.jar" ]; then
  java -jar "target/web-1.0.0.jar" --spring.profiles.active=seminar,upgrade
else
  echo "Đặt Nhom09_Upgrade_Demo.jar cạnh thư mục hosobaohiem, hoặc build bằng Maven trước."
  exit 1
fi
