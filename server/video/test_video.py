import unittest
from unittest.mock import patch
import video

key = ("a"*26, "call1")
sdp = "v=0\r\nm=video 9 UDP/TLS/RTP/SAVPF 96\r\n"


class TestVideo(unittest.TestCase):
    def setUp(self):
        video.rooms.clear()
        self.id = self.send("a", "invite")["id"]

    def send(self, me, action, **args):
        msg = dict(device=me*36, id=getattr(self, "id", ""), action=action)
        return video.exchange(key, me, dict(msg, **args))

    def test_consent(self):
        self.assertEqual(self.send("b","poll")["state"], "invited")
        with self.assertRaises(PermissionError):
            self.send("a","offer",sdp=sdp)
        with self.assertRaises(ValueError):
            self.send("a","accept")
        self.send("b","accept")
        with self.assertRaises(ValueError):
            self.send("a","offer",sdp=sdp+"m=audio 9 RTP 0\r\n")
        self.send("a","offer",sdp=sdp)
        self.assertEqual(self.send("b","poll")["sdp"], sdp)
        self.send("b","answer",sdp=sdp)
        self.assertEqual(self.send("a","poll")["state"], "live")
        self.assertEqual(self.send("a","poll")["sdp"], sdp)
        self.send("b","end")
        self.assertEqual(self.send("a","poll")["state"], "idle")

    def test_stale(self):
        self.send("a","end",id="wrong")
        self.assertEqual(self.send("b","invite")["state"],"busy")
        self.assertEqual(self.send("a","poll",device="c"*36)["state"],"busy")
        video.rooms[key]["expiry"] = 0
        self.assertEqual(self.send("a","poll")["state"], "idle")

    def test_decline(self):
        self.send("b","end")
        self.assertFalse(video.rooms)

    @patch("video.mattermost")
    def test_authorize(self, mm):
        for kind, name, members, valid in [
            ("D","a__b","ab",True), ("D","a__b","a",False),
            ("D","a__b","abc",False), ("O","a__b","ab",False),
            ("D","b__c","bc",False), ("D","a__b","ac",False)]:
            mm.side_effect = [{"id":"a"}, {"type":kind,"name":name},
                {"call":{"id":"call1","sessions":[{"user_id":u} for u in members]}}]
            if valid:
                self.assertEqual(video.authorize(key[0],"token"), (key,"a"))
            else:
                with self.assertRaises(PermissionError):
                    video.authorize(key[0],"token")


if __name__ == "__main__":
    unittest.main()
