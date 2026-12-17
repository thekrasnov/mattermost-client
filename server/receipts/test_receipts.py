import tempfile, unittest, threading, http.client
from unittest.mock import patch
import receipts as r

a,b,c,p,q,x,y = [i*26 for i in "abcpqxy"]

def mock(user,path,ids=None):
    if path=="users/me": return {"id":user}
    if path=="channels/"+c: return {"id":c,"name":a+"__"+b,"type":"D"}
    assert path=="posts/ids"
    return [dict(id=i,channel_id=x if i==x else c,user_id=a if i!=q else b,
                 delete_at=int(i==y)) for i in ids]

class Test(unittest.TestCase):
    def setUp(self):
        tmp=tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        r.DB=tmp.name+"/db"
        r.initialize()
        m=patch.object(r,"mm",mock)
        m.start()
        self.addCleanup(m.stop)

    def call(self,user,seen=[],check=[]):
        return r.sync(user,dict(channel=c,seen=seen,check=check))["read"]

    def test_flow(self):
        self.assertEqual(self.call(a,[p],[p]),[])
        for _ in range(2):
            self.assertEqual(self.call(b,[p,q,x,y],[q]),[])
        r.initialize()
        self.assertEqual(self.call(a,[q],[p,x,y]),[p])
        self.assertEqual(self.call(b,[],[q]),[q])
        self.assertEqual(self.call(b,[],[p]),[])

    def test_reject(self):
        for args,status in [((x,[p]),403),((b,[p]*61),400),((a,["bad"]),400)]:
            with self.assertRaises(r.Failure) as exc: self.call(*args)
            self.assertEqual(exc.exception.args[0],status)
        self.assertEqual(self.call(a,[],[p]),[])

    def test_probe(self):
        with r.ThreadingHTTPServer(("127.0.0.1",0),r.Handler) as server:
            threading.Thread(target=server.handle_request,daemon=True).start()
            conn=http.client.HTTPConnection(*server.server_address,timeout=3)
            conn.request("POST",r.ROUTE)
            self.assertEqual(conn.getresponse().status,401)
            conn.close()

if __name__=="__main__": unittest.main()
