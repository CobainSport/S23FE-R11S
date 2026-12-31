# Kareleri kosedeki isaretlerden hizalar; gri, renk, netlik ve parlak/koyu ayrimini olcer.
import sys,re,json,numpy as np
from PIL import Image; sys.path.insert(0,'/home/cobainsport/android/kamera-test'); from bul import ara
D=sys.argv[1].rstrip('/')+'/'; W,H=2560,1440
KOSE=[(80,80),(W-80,80),(W-80,H-80),(80,H-80)]; TAH=[(872,872),(3740,880),(3768,2440),(828,2400)]
src=open('/home/cobainsport/android/kamera-test/kart.py').read(); CC=eval(re.search(r'CC=(\[.*?\])\n',src,re.S)[1])
def kose(g,x,y):
    # ortadaki kucuk beyaz kare: siyahla cevrili parlak bolgenin agirlik merkezi
    for _ in range(4):
        p=g[y-55:y+55,x-55:x+55]; m=np.clip(p-(p.min()+p.max())/2,0,None); yy,xx=np.mgrid[-55:55,-55:55]; r=(xx**2+yy**2)<48**2; m=m*r
        x,y=int(round(x+(m*xx).sum()/m.sum())),int(round(y+(m*yy).sum()/m.sum()))
    return x,y
def hom(a,b):
    A=[]; 
    for (x,y),(u,v) in zip(a,b): A+=[[x,y,1,0,0,0,-u*x,-u*y,-u],[0,0,0,x,y,1,-v*x,-v*y,-v]]
    return np.linalg.svd(np.array(A,float))[2][-1].reshape(3,3)
def lab(c):
    c=np.asarray(c,float)/255; c=np.where(c<=.04045,c/12.92,((c+.055)/1.055)**2.4)
    x=c@np.array([[.4124,.2126,.0193],[.3576,.7152,.1192],[.1805,.0722,.9505]])/np.array([.9505,1,1.089]); f=np.where(x>.008856,np.cbrt(x),7.787*x+16/116)
    return np.stack([116*f[...,1]-16,500*(f[...,0]-f[...,1]),200*(f[...,1]-f[...,2])],-1)
def ac(k,n):
    im=np.asarray(Image.open(f'{D}{k}-{n}.jpg').convert('RGB')).astype(float); g=im@[.299,.587,.114]
    M=hom(KOSE,[kose(g,*[2*v for v in ara(g[::2,::2],t[0]//2,t[1]//2)]) for t in TAH]); P=lambda x,y:(lambda q:(int(round(q[0]/q[2])),int(round(q[1]/q[2]))))(M@[x,y,1])
    def al(x,y,r=16): u,v=P(x,y); return im[v-r:v+r,u-r:u+r].reshape(-1,3)
    return im,g,P,al
R={}
for n in(1,2,3):
    im,g,P,al=ac('kart1',n)
    gri=[al(270+i*101,1160).mean(0) for i in range(21)]; cc=np.array([al(310+(i%6)*200,270+(i//6)*200).mean(0) for i in range(24)])
    net={}
    for j,p in enumerate((12,8,6,4,3,2)):
        (x0,y0),(x1,y1)=P(1520,805+j*40),P(2320,805+j*40); t=np.linspace(0,1,(x1-x0)*2); s=g[np.round(y0+(y1-y0)*t).astype(int),np.round(x0+(x1-x0)*t).astype(int)]
        lo,hi=np.percentile(s,5),np.percentile(s,95); net[p]=round((hi-lo)/(hi+lo)*100)
    zem=[al(x,y,30).mean(0).round().astype(int).tolist() for x,y in((1280,60),(60,720),(2500,720),(1280,1380),(1400,700))]
    R[n]=(np.array(gri),cc,net,zem,[al(270+i*101,1160).std(0).mean() for i in(4,10)])
g1=np.mean([R[n][0] for n in R],0); c1=np.mean([R[n][1] for n in R],0)
print('GRI kart->foto (R G B)'); print('  '.join(f'{round(i*255/20)}:{"/".join(str(int(round(v))) for v in g1[i])}' for i in range(21)))
print('zemin 118 (ust,sol,sag,alt,orta)',R[1][3]); print('netlik kontrast % (cizgi piksel)',R[1][2]); print('kum (std) koyu/orta',[round(float(x),2) for x in R[1][4]])
print('kareler arasi en buyuk fark',round(float(max(np.abs(R[a][1]-R[b][1]).max() for a in R for b in R)),1))
L0,L1=lab(CC),lab(c1); ch=lambda l:np.hypot(l[...,1],l[...,2]); hu=lambda l:np.degrees(np.arctan2(l[...,2],l[...,1]))
AD='koyu ten,acik ten,gok,yaprak,mor cicek,turkuaz,turuncu,morumsu mavi,kirmizimsi,mor,sari yesil,turuncu sari,mavi,yesil,kirmizi,sari,macenta,camgobegi'.split(',')
for i,a in enumerate(AD): print(f'{a:14s} kart {CC[i]} foto {tuple(int(round(v)) for v in c1[i])} L {L0[i,0]:.0f}->{L1[i,0]:.0f} doygunluk x{ch(L1[i])/ch(L0[i]):.2f} ton {(hu(L1[i])-hu(L0[i])+180)%360-180:+.0f}')
for n in(1,):
    im,g,P,al=ac('kart2',n)
    print('KART2 parlak:',{v:al(300+(i%3)*320,600+(i//3)*500).mean(0).round().astype(int).tolist() for i,v in enumerate((254,250,245,235,220,200))},'beyaz',al(230,1000,8).mean(0).round().astype(int).tolist())
    print('KART2 koyu:',{v:al(1360+(i%3)*340+130,600+(i//3)*500).mean(0).round(1).tolist() for i,v in enumerate((4,10,18,40,60,85))},'zemin26',al(1290,700,8).mean(0).round(1).tolist())
