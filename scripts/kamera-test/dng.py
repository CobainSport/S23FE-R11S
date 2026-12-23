# Sikistirilmamis DNG okuyucu: ham sayilar + gerekli etiketler
import struct,numpy as np
T={1:'B',2:'c',3:'H',4:'I',5:'II',7:'B',8:'h',9:'i',10:'ii',11:'f',12:'d'}
def oku(p):
    b=open(p,'rb').read(); e='<' if b[:2]==b'II' else '>'; tags={}
    def ifd(o):
        r={}
        for i in range(struct.unpack_from(e+'H',b,o)[0]):
            t,ty,n=struct.unpack_from(e+'HHI',b,o+2+i*12); f=T.get(ty,'B'); s=struct.calcsize(e+f)*n; q=o+10+i*12
            if s>4: q=struct.unpack_from(e+'I',b,q)[0]
            if s<=4000000: r[t]=struct.unpack_from(e+f*n,b,q) if ty not in(2,7) else b[q:q+s]
            if ty in(5,10): v=r[t]; r[t]=tuple(v[k]/(v[k+1] or 1) for k in range(0,len(v),2))
        return r
    m=ifd(struct.unpack_from(e+'I',b,4)[0]); kids=[ifd(o) for o in m.get(330,())]; ex=ifd(m[34665][0]) if 34665 in m else {}
    a=next(d for d in [m]+kids if d.get(262,(0,))[0]==32803); W,H=a[256][0],a[257][0]
    assert a[259][0]==1 and a[258][0]==16,(a[259],a[258])
    raw=np.concatenate([np.frombuffer(b,e+'u2',c//2,o) for o,c in zip(a[273],a[279])]).reshape(H,W)
    return raw,{**m,**a},ex
