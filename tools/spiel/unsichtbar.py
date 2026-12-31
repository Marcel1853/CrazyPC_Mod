"""Steuert ein Test-Minecraft auf dem unsichtbaren Bildschirm :98, ohne den echten Desktop zu berühren.

  Xvfb :98 -screen 0 1280x800x24 +extension GLX &
  DISPLAY=:98 WAYLAND_DISPLAY= CRAZYPC_WELT=GPS ./gradlew --offline runClient
  unsichtbar.py cmd "/time set noon" + wait 1 + click 640 400 3 + shot bild.png

Mehrere Schritte trennt ein +. gui X Y und slot X Y rechnen für das Fenster 854×480 mit GUI-Größe 2.
"""
import os,sys,time,ctypes as C,subprocess as P
os.environ["DISPLAY"]=":98"
X,T=C.CDLL("libX11.so.6"),C.CDLL("libXtst.so.6")
X.XOpenDisplay.restype=C.c_void_p; X.XStringToKeysym.restype=C.c_ulong; X.XStringToKeysym.argtypes=[C.c_char_p]; X.XKeysymToKeycode.argtypes=[C.c_void_p,C.c_ulong]
NACH_V = os.environ.get("CRAZYPC_WELT") == "GPS21"   # 1.21.1 tippt beim Einfügen zusätzlich ein v
D=C.c_void_p(X.XOpenDisplay(None))
def pr(n,d): T.XTestFakeKeyEvent(D,X.XKeysymToKeycode(D,X.XStringToKeysym(n.encode())),int(d),0); X.XFlush(D); time.sleep(.06)
def key(n): pr(n,1); pr(n,0)
def move(x,y): T.XTestFakeMotionEvent(D,-1,int(x),int(y),0); X.XFlush(D); time.sleep(.15)
def click(x=None,y=None,b=1,n=1):
    if x is not None: move(x,y)
    for _ in range(int(n)):
        for d in(1,0): T.XTestFakeButtonEvent(D,int(b),d,0); X.XFlush(D); time.sleep(.09)
def text(s):
    P.run(["xclip","-selection","clipboard"],input=s.encode(),stdout=P.DEVNULL,stderr=P.DEVNULL); pr("Control_L",1); key("v"); pr("Control_L",0); time.sleep(.15)
def cmd(*l):
    for s in l: key("t"); time.sleep(.5); text(s); key("BackSpace") if NACH_V else None; key("Return"); time.sleep(.4)
def shot(p): P.run(["import","-window","root",p],check=True)
def wait(s): time.sleep(float(s))
def slot(x,y,b=1): click(213+2*(125+float(x)),160+2*(4+float(y)),b)
def shift(x,y): pr('Shift_L',1); slot(x,y); pr('Shift_L',0); time.sleep(.3)
def rad(n):   # Schleichen + Mausrad, n > 0 nach oben
    pr('Shift_L',1); time.sleep(.2)
    for _ in range(abs(int(n))): click(b=4 if int(n)>0 else 5)
    pr('Shift_L',0); time.sleep(.2)
def gui(x,y): click(213+2*float(x),160+2*float(y))
a=sys.argv[1:]
while a:
    f=a.pop(0); args=[]
    while a and a[0]!="+": args.append(a.pop(0))
    if a: a.pop(0)
    globals()[f](*args)
