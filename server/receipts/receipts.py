"""Loopback-only read receipts for direct messages."""
import json
import re
import sqlite3
import threading
from contextlib import closing
from http.client import HTTPConnection, HTTPException
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

DB = "/var/lib/bolivar-read/marks.db"
ROUTE = "/bolivar/read/v1"
ID = re.compile("[a-z0-9]{26}")
slots = threading.BoundedSemaphore(16)


class Failure(Exception):
    pass


def mm(token, path, ids=None):
    with closing(HTTPConnection("127.0.0.1", 8065, timeout=3)) as conn:
        conn.request("GET" if ids is None else "POST", "/api/v4/" + path,
                     None if ids is None else json.dumps(ids),
                     {"Authorization": token, "Content-Type": "application/json"})
        response = conn.getresponse()
        if response.status != 200:
            raise Failure(response.status if response.status in (401,403,429) else 502)
        return json.loads(response.read(8*1024*1024))


def initialize():
    with closing(sqlite3.connect(DB)) as db:
        db.execute("""CREATE TABLE IF NOT EXISTS marks (
            channel TEXT, post TEXT, reader TEXT,
            PRIMARY KEY(channel,post,reader)) WITHOUT ROWID""")


def sync(token, data):
    if not isinstance(data, dict):
        raise Failure(400)
    channel = data.get("channel")
    seen, check = data.get("seen"), data.get("check")
    if not isinstance(channel,str) or not ID.fullmatch(channel):
        raise Failure(400)
    for group in (seen,check):
        if not isinstance(group,list) or len(group)>60 or any(
                not isinstance(i,str) or not ID.fullmatch(i) for i in group):
            raise Failure(400)
    me = mm(token,"users/me")["id"]
    chat = mm(token,"channels/"+channel)
    members = chat["name"].split("__")
    if (chat["type"]!="D" or chat["id"]!=channel or chat.get("delete_at")
            or len(members)!=2 or me not in members or len(set(members))!=2
            or not all(ID.fullmatch(i) for i in members)):
        raise Failure(403)
    peer = next(i for i in members if i!=me)
    ids = list(dict.fromkeys(seen+check))
    authors = {}
    for start in range(0,len(ids),60):
        posts = mm(token,"posts/ids",ids[start:start+60])
        if isinstance(posts,dict):
            posts = list(posts["posts"].values())
        for p in posts:
            if p["channel_id"]==channel and not p.get("delete_at"):
                authors[p["id"]] = p["user_id"]
    with closing(sqlite3.connect(DB,timeout=2)) as db, db:
        if seen:
            db.executemany("INSERT OR IGNORE INTO marks VALUES (?,?,?)",
                           [(channel,i,me) for i in seen if authors.get(i)==peer])
        return {"read":[i for i in check if authors.get(i)==me and
                        db.execute("SELECT 1 FROM marks WHERE channel=? AND post=? AND reader=?",
                                   (channel,i,peer)).fetchone()]}


class Handler(BaseHTTPRequestHandler):
    def log_message(self,*args):
        pass

    def reply(self,status,data=None):
        body = json.dumps(data or {"read":[]}).encode()
        self.send_response(status)
        self.send_header("Content-Type","application/json")
        self.send_header("Cache-Control","no-store")
        self.send_header("Content-Length",str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_POST(self):
        if self.path!=ROUTE:
            return self.reply(404)
        token = self.headers.get("Authorization","")
        if not re.fullmatch(r"Bearer [!-~]{1,2048}",token,re.I):
            return self.reply(401)
        if not slots.acquire(False):
            return self.reply(503)
        try:
            self.connection.settimeout(5)
            try:
                size = int(self.headers.get("Content-Length","0"))
                if not 0<size<=8192:
                    raise Failure(400)
                data = json.loads(self.rfile.read(size))
            except (ValueError,RecursionError):
                raise Failure(400)
            result = sync(token,data)
        except Failure as exc:
            return self.reply(exc.args[0])
        except (OSError,HTTPException,ValueError,KeyError,TypeError,AttributeError,sqlite3.Error):
            return self.reply(502)
        finally:
            slots.release()
        self.reply(200,result)


if __name__=="__main__":
    initialize()
    ThreadingHTTPServer(("127.0.0.1",8078),Handler).serve_forever()
