# Ham karelerden monitor olcumu: gri egrisi (gamma), grilerde renk kaymasi, beyaz noktasi, ana renkler
import sys,json,numpy as np; sys.path.insert(0,'/home/cobainsport/android/kamera-test'); from dng import oku; from bul import ara
D=sys.argv[1].rstrip('/')+'/'; W,H=2560,1440; Y=json.load(open('/home/cobainsport/android/kamera-test/m-kart.json'))
KOSE=[(80,80),(W-80,80),(W-80,H-80),(80,H-80)]; TAH=[(436,436),(1870,440),(1884,1220),(414,1200)]
def kose(g,x,y):
    for _ in range(4):
        p=g[y-28:y+28,x-28:x+28]; m=np.clip(p-(p.min()+p.max())/2,0,None); yy,xx=np.mgrid[-28:28,-28:28]; m=m*((xx**2+yy**2)<24**2)
        x,y=int(round(x+(m*xx).sum()/m.sum())),int(round(y+(m*yy).sum()/m.sum()))
    return x,y
def hom(a,b):
    A=[]
    for (x,y),(u,v) in zip(a,b): A+=[[x,y,1,0,0,0,-u*x,-u*y,-u],[0,0,0,x,y,1,-v*x,-v*y,-v]]
    return np.linalg.svd(np.array(A,float))[2][-1].reshape(3,3)
def kare(k):
    r,m,e=oku(D+k+'.dng'); r=r.astype(float); im=np.stack([r[1::2,0::2],(r[0::2,0::2]+r[1::2,1::2])/2,r[0::2,1::2]],-1)
    M=hom(KOSE,[kose(im[...,1],*ara(im[...,1],*t)) for t in TAH])
    def al(x,y,n=22): q=M@[x,y,1]; u,v=int(round(q[0]/q[2])),int(round(q[1]/q[2])); return im[v-n:v+n,u-n:u+n].reshape(-1,3)
    return im,al,m
mer=lambda i:(200+(i%8)*275+115,130+(i//8)*240+100)
CM=None
import os
for mod in[m for m in('hdr','sdr') if os.path.exists(D+m+'-renk.dng')]:
    F,fa,m=kare(mod+'-beyaz'); fl={i:fa(*mer(i)).mean(0) for i in range(40)}; CM=np.array(m[50721]).reshape(3,3); FM=np.array(m[50964]).reshape(3,3); CM2=np.array(m[50722]).reshape(3,3)
    G=[]
    for k in('gri1','gri2'):
        im,al,_=kare(f'{mod}-{k}'); d={int(i):(c,al(*mer(int(i)))) for i,c in Y['m-gri'].items()}
        ust=max((v>=1015).mean() for c,v in d.values()); o={i:v.mean(0)/fl[i] for i,(c,v) in d.items()}
        w=np.array([o[i] for i,(c,v) in d.items() if c[0]==255]); b=np.array([o[i] for i,(c,v) in d.items() if c[0]==0])
        # siyah: parlama + panelin siyahi; konuma gore duzlem
        Z=lambda ids:np.array([[1,mer(i)[0]/W,mer(i)[1]/H] for i in ids]); ib=[i for i,(c,v) in d.items() if c[0]==0]; iw=[i for i,(c,v) in d.items() if c[0]==255]
        pb=np.linalg.lstsq(Z(ib),b,rcond=None)[0]; pw=np.linalg.lstsq(Z(iw),w,rcond=None)[0]
        print(mod,k,'beyaz/duz',w.mean(0).round(3),'dagilim %',(w.std(0)/w.mean(0)*100).round(1),'siyah/beyaz %',(b.mean(0)/w.mean(0)*100).round(2),'tasan',round(float(ust),3))
        G.append({c[0]:((o[i]-(Z([i])@pb)[0])/((Z([i])@pw)[0]-(Z([i])@pb)[0])) for i,(c,v) in d.items() if 0<c[0]<255})
    print('fark iki cekim (en buyuk, %):',round(max(float(np.abs(G[0][v]-G[1][v]).max()) for v in G[0])*100,2))
    print(' kart   isik%   sRGB%  g2.2%  gamma |  R/G    B/G (beyaza gore)')
    for v in sorted(G[0]):
        a=(G[0][v]+G[1][v])/2; x=v/255; s=x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4
        print(f'{v:4d} {a[1]*100:7.2f} {s*100:7.2f} {x**2.2*100:6.2f}  {np.log(max(a[1],1e-6))/np.log(x):5.2f} | {a[0]/a[1]:6.3f} {a[2]/a[1]:6.3f}')
    # mercek merkezinde beyaz ve ana renkler -> yaklasik xy (D65 matrisi)
    im,al,_=kare(mod+'-renk'); d={int(i):(tuple(c),al(*mer(int(i))).mean(0)) for i,c in Y['m-renk'].items()}
    ce=fl[19]; bl=np.mean([v/fl[i] for i,(c,v) in d.items() if c==(0,0,0)],0)
    def xy(cam):
        r=[]
        for M in(CM,CM2): X=np.linalg.inv(M)@cam; r.append((X[:2]/X.sum()).round(3).tolist())
        return r
    print('beyaz ham R/G B/G',(ce/ce[1]).round(3),'xy (D65 / ikinci isik)',xy(ce))
    for c in((255,0,0),(0,255,0),(0,0,255),(0,255,255),(255,0,255),(255,255,0)):
        i=next(i for i,(q,v) in d.items() if q==c); v=(d[i][1]/fl[i]-bl)*ce; print(' ',c,'xy',xy(v)[0])
