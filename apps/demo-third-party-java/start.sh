#!/usr/bin/env bash
# 本机示例启动脚本。密钥不入库：放 .env.local（已被 .gitignore 排除），或用环境变量传入。
set -e
cd "$(dirname "$0")"

if [ -f .env.local ]; then
  set -a
  # shellcheck disable=SC1091
  . ./.env.local
  set +a
fi

export PORT="${PORT:-9600}"
export ISSUER="${ISSUER:-http://localhost:9000}"
export CLIENT_ID="${CLIENT_ID:-demo-third-party-java}"

if [ -z "${CLIENT_SECRET:-}" ]; then
  echo "缺少 CLIENT_SECRET：在 .env.local 里配置，或先到控制台「应用管理」重置密钥。" >&2
  exit 1
fi

exec java -jar target/demo-third-party-java.jar
