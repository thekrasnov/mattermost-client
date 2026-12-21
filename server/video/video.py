"""Short-lived bilateral video signaling for active Mattermost direct calls."""
import http.client
import json
import re
import secrets
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

rooms = {}
lock = threading.Lock()
route = "/bolivar/video/v1"


def mattermost(path, bearer):
    conn = http.client.HTTPConnection("127.0.0.1", 8065, timeout=3)
    try:
        conn.request("GET", path, headers={"Authorization": bearer})
        res = conn.getresponse()
        if res.status != 200:
            raise PermissionError()
        return json.loads(res.read(512000))
    finally:
        conn.close()


def authorize(channel, bearer):
    if not re.fullmatch("[a-z0-9]{26}", channel):
        raise ValueError()
    me = mattermost("/api/v4/users/me", bearer)["id"]
    dm = mattermost("/api/v4/channels/" + channel, bearer)
    pair = dm["name"].split("__")
    if dm["type"] != "D" or len(pair) != 2 or len(set(pair)) != 2 or me not in pair:
        raise PermissionError()
    call = mattermost("/plugins/com.mattermost.calls/" + channel, bearer).get("call")
    if not call or not call.get("id"):
        raise PermissionError()
    active = [s["user_id"] for s in call.get("sessions") or []]
    if sorted(active) != sorted(pair):
        raise PermissionError()
    return (channel, call["id"]), me


def cleanup():
    now = time.monotonic()
    for key in list(rooms):
        if rooms[key]["expiry"] <= now:
            del rooms[key]


def exchange(key, me, msg):
    device = msg["device"]
    if not re.fullmatch("[0-9a-f-]{36}", device):
        raise ValueError()
    action = msg["action"]
    with lock:
        cleanup()
        room = rooms.get(key)
        now = time.monotonic()
        if action == "invite":
            if room or len(rooms) >= 500:
                return {"state": "busy"}
            room = rooms[key] = dict(id=secrets.token_hex(16), owner=me,
                                     devices={me: device}, expiry=now+35)
        if not room:
            return {"state": "idle"}
        if room["devices"].get(me, device) != device:
            return {"state": "busy"}
        if action not in ("poll", "invite") and msg.get("id") != room["id"]:
            return {"state": "idle"}
        owner = room["owner"] == me
        if action == "end":
            del rooms[key]
            return {"state": "idle"}
        if action == "accept" and not owner:
            room["devices"][me] = device
            room["expiry"] = now+35
        elif action in ("offer", "answer"):
            if len(room["devices"]) != 2 or owner != (action == "offer"):
                raise PermissionError()
            if action in room or (not owner and "offer" not in room):
                raise ValueError()
            sdp = msg["sdp"]
            if not isinstance(sdp, str) or not sdp.startswith("v=0\r\n") or len(sdp)>60000:
                raise ValueError()
            media = [line for line in sdp.splitlines() if line.startswith("m=")]
            if len(media) != 1 or not media[0].startswith("m=video "):
                raise ValueError()
            room[action] = sdp
        elif action not in ("poll", "invite"):
            raise ValueError()
        state = "accepted" if len(room["devices"]) == 2 else "invited"
        if "answer" in room:
            state = "live"
            room.setdefault("seen", {})[me] = now
            if len(room["seen"]) == 2:
                room["expiry"] = min(room["seen"].values()) + 25
        return dict(state=state, id=room["id"], owner=owner,
                    sdp=room.get("answer" if owner else "offer", ""))


class Handler(BaseHTTPRequestHandler):
    timeout = 8

    def log_message(self, *args):
        pass

    def reply(self, status, result):
        data = json.dumps(result).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        if self.path != route:
            return self.reply(404, {})
        token = self.headers.get("Authorization", "")
        if not token.startswith("Bearer ") or len(token) < 8:
            return self.reply(401, {})
        try:
            n = int(self.headers.get("Content-Length", "0"))
            if not 0 < n <= 131072:
                raise ValueError()
            msg = json.loads(self.rfile.read(n))
            key, me = authorize(msg["channel"], token)
            result = exchange(key, me, msg)
        except PermissionError:
            return self.reply(403, {})
        except (ValueError, KeyError, TypeError, AttributeError):
            return self.reply(400, {})
        except (OSError, http.client.HTTPException):
            return self.reply(503, {})
        self.reply(200, result)


class Server(ThreadingHTTPServer):
    def service_actions(self):
        with lock:
            cleanup()

    def handle_error(self, *args):
        pass


if __name__ == "__main__":
    Server(("127.0.0.1", 8079), Handler).serve_forever()
