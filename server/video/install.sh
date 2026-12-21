#!/bin/bash
# First installation on the Bolivar Ubuntu host. Run from a reviewed checkout.
set -euo pipefail
cd "$(dirname "$0")"
[[ $EUID = 0 ]] || { echo 'Run with sudo'; exit 1; }
site=$(readlink -f /etc/nginx/sites-enabled/mattermost-local)
snippet=/etc/nginx/snippets/bolivar-video.conf
unit=/etc/systemd/system/bolivar-video.service
dir=/opt/bolivar-video
for path in "$unit" "$snippet" "$dir"; do
    if [[ -e "$path" ]]; then echo "Already exists: $path"; exit 1; fi
done
if [[ -n $(ss -lntH 'sport = :8079') ]]; then echo '8079 busy'; exit 1; fi
nginx -t
[[ $(grep -Ec '^[[:space:]]*server_name[[:space:]]+chat\.bolivar\.ru;[[:space:]]*$' "$site") == 1 ]]
! grep -q 'bolivar-video.conf' "$site" || exit 1
curl -fsS --max-time 5 http://127.0.0.1:8065/api/v4/system/ping >/dev/null
backup=$(mktemp /root/mattermost-before-video.XXXXXXXX)
cp -p "$site" "$backup"
echo "Nginx backup: $backup"
rollback() {
    set +e
    cp -p "$backup" "$site"
    nginx -t && systemctl reload nginx
    systemctl disable --now bolivar-video.service
    rm -f "$unit" "$snippet" "$dir/video.py"
    rmdir "$dir"
    systemctl daemon-reload
}
trap rollback ERR
install -d -m 755 "$dir"
install -m 644 video.py "$dir/"
cat >"$unit" <<'UNIT'
[Unit]
Description=Bolivar direct video signaling
After=network.target mattermost.service
[Service]
DynamicUser=yes
ExecStart=/usr/bin/python3 -I -B /opt/bolivar-video/video.py
Restart=on-failure
RestartSec=5
NoNewPrivileges=yes
ProtectHome=yes
ProtectSystem=strict
PrivateTmp=yes
PrivateDevices=yes
RestrictAddressFamilies=AF_INET
LimitCORE=0
MemoryMax=192M
TasksMax=64
[Install]
WantedBy=multi-user.target
UNIT
systemctl daemon-reload
systemctl enable --now bolivar-video
sleep 1
probe() {
    local code
    code=$(curl -sS --max-time 5 --noproxy '*' -o /dev/null -w '%{http_code}' -X POST "$@") || return 1
    echo "HTTP $code"
    [[ $code == 401 ]]
}
probe http://127.0.0.1:8079/bolivar/video/v1
cat >"$snippet" <<'NGINX'
location = /bolivar/video/v1 {
    client_max_body_size 128k;
    client_body_buffer_size 128k;
    proxy_pass http://127.0.0.1:8079;
    proxy_set_header Authorization $http_authorization;
    proxy_set_header Cookie "";
    proxy_set_header Connection close;
    proxy_cache off;
    proxy_buffering off;
    proxy_read_timeout 12s;
    access_log off;
}
NGINX
sed -i '/^[[:space:]]*server_name[[:space:]]\+chat\.bolivar\.ru;[[:space:]]*$/a\    include /etc/nginx/snippets/bolivar-video.conf;' "$site"
nginx -t
systemctl reload nginx
sleep 1
probe --resolve chat.bolivar.ru:9443:127.0.0.1 https://chat.bolivar.ru:9443/bolivar/video/v1
curl -fsS --max-time 5 --noproxy '*' --resolve chat.bolivar.ru:9443:127.0.0.1 https://chat.bolivar.ru:9443/api/v4/system/ping >/dev/null
trap - ERR
echo "Video signaling online. Mattermost ping OK."
