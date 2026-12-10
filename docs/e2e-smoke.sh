#!/usr/bin/env bash
set -u
BASE="http://localhost:9100"
JAR=/tmp/cj.txt
rm -f "$JAR"

echo "== 1. 登录页 =="
curl -s -c "$JAR" "$BASE/login" -o /tmp/login.html -w "GET /login -> %{http_code}\n"
CSRF=$(grep -o 'name="_csrf" value="[^"]*"' /tmp/login.html | head -1 | sed 's/.*value="//; s/"$//')
echo "csrf=${CSRF:0:16}..."

echo "== 2. 表单登录 =="
curl -s -b "$JAR" -c "$JAR" -o /dev/null -w "POST /login -> %{http_code} %{redirect_url}\n" \
  -X POST "$BASE/login" \
  --data-urlencode "username=admin" \
  --data-urlencode "password=Admin@12345" \
  --data-urlencode "_csrf=$CSRF"

echo "== 3. 当前管理员 =="
curl -s -b "$JAR" "$BASE/admin/api/me" -w " <- %{http_code}\n"

echo "== 4. 客户端列表 =="
CLIENT_JSON=$(curl -s -b "$JAR" "$BASE/admin/api/clients?keyword=demo-spa")
echo "$CLIENT_JSON" | head -c 300; echo
CID=$(echo "$CLIENT_JSON" | python -c "import sys,json;d=json.load(sys.stdin);print(d[0]['id'] if d else '')")

echo "== 5. 关闭同意页（便于自动化验证） =="
cat > /tmp/update.json <<JSON
{
  "clientId": "demo-spa",
  "clientName": "演示单页应用",
  "clientType": "PUBLIC_SPA",
  "redirectUris": ["http://localhost:5173/callback"],
  "postLogoutRedirectUris": ["http://localhost:5173/"],
  "scopes": ["openid", "profile", "roles"],
  "accessTokenTtlMinutes": 30,
  "refreshTokenTtlMinutes": 120,
  "requireConsent": false,
  "accessPolicy": "ALL",
  "appUrl": "http://localhost:5173",
  "remark": "端到端验证用"
}
JSON
curl -s -b "$JAR" -H "Content-Type: application/json" -X PUT "$BASE/admin/api/clients/$CID" \
  --data-binary @/tmp/update.json -o /dev/null -w "PUT /clients/$CID -> %{http_code}\n"

echo "== 6. 授权码 + PKCE =="
VERIFIER=$(openssl rand -base64 64 | tr -d '=+/\n' | cut -c1-64)
CHALLENGE=$(printf '%s' "$VERIFIER" | openssl dgst -sha256 -binary | openssl base64 -A | tr '+/' '-_' | tr -d '=')
echo "verifier=$VERIFIER"
echo "challenge=$CHALLENGE"

AUTH_URL="$BASE/oauth2/authorize?response_type=code&client_id=demo-spa&redirect_uri=http%3A%2F%2Flocalhost%3A5173%2Fcallback&scope=openid%20profile%20roles&state=xyz&code_challenge=$CHALLENGE&code_challenge_method=S256"
LOC=$(curl -s -b "$JAR" -o /dev/null -w "%{redirect_url}" "$AUTH_URL")
echo "authorize -> $LOC"
CODE=$(printf '%s' "$LOC" | sed -n 's/.*[?&]code=\([^&]*\).*/\1/p')

if [ -z "$CODE" ]; then echo "未取得授权码，终止"; exit 1; fi
echo "code=${CODE:0:20}..."

echo "== 7. 换取令牌 =="
TOKEN_JSON=$(curl -s -X POST "$BASE/oauth2/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  --data-urlencode "grant_type=authorization_code" \
  --data-urlencode "client_id=demo-spa" \
  --data-urlencode "code=$CODE" \
  --data-urlencode "redirect_uri=http://localhost:5173/callback" \
  --data-urlencode "code_verifier=$VERIFIER")
echo "$TOKEN_JSON" | python -c "
import sys,json,base64
d=json.load(sys.stdin)
if 'access_token' not in d:
    print('TOKEN ERROR:', json.dumps(d, ensure_ascii=False)); sys.exit(0)
print('keys=', sorted(d.keys()))
print('token_type=', d.get('token_type'), 'expires_in=', d.get('expires_in'), 'scope=', d.get('scope'))
print('id_token_present=', 'id_token' in d, 'refresh_token_present=', 'refresh_token' in d)
payload=d['access_token'].split('.')[1]
payload+='='*(-len(payload)%4)
print('claims=', json.dumps(json.loads(base64.urlsafe_b64decode(payload)), ensure_ascii=False))
open('access_token.txt','w').write(d['access_token'])
"

echo "== 8. userinfo =="
AT=$(cat access_token.txt 2>/dev/null)
curl -s -H "Authorization: Bearer $AT" "$BASE/userinfo" -w "\n<- %{http_code}\n"

echo "== 9. JWKS =="
curl -s "$BASE/oauth2/jwks" | head -c 200; echo
