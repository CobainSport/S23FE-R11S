# Monitor olcum kartlari: duz beyaz, gri basamaklar, renkler. Siyah/beyaz hucreler parlama ve kose kararmasi icin.
from PIL import Image,ImageDraw
import random,json
W,H=2560,1440; random.seed(7)
def cerceve(bg):
    im=Image.new('RGB',(W,H),bg); d=ImageDraw.Draw(im)
    for x,y in((30,30),(W-130,30),(30,H-130),(W-130,H-130)):
        d.rectangle((x-15,y-15,x+115,y+115),fill='white'); d.rectangle((x,y,x+100,y+100),fill='black'); d.rectangle((x+35,y+35,x+65,y+65),fill='white')
    return im,d
K,B=(0,0,0),(255,255,255)
gri=[(v,)*3 for v in(8,16,24,32,40,48,64,80,96,112,128,144,160,176,192,208,224,240)]
renk=[tuple(v if j==c else 0 for j in range(3)) for c in range(3) for v in(64,128,192,255)]+[(0,255,255),(255,0,255),(255,255,0),(128,128,128)]
SAB={0:K,7:K,18:K,21:K,32:K,39:K,3:B,12:B,16:B,23:B,28:B,35:B}
def kart(ad,l):
    im,d=cerceve((186,)*3); bos=[i for i in range(40) if i not in SAB]; random.shuffle(bos); y={**SAB}
    for i,c in zip(bos,l): y[i]=c
    for i,c in y.items(): x0,y0=200+(i%8)*275,130+(i//8)*240; d.rectangle((x0,y0,x0+230,y0+200),fill=c)
    im.save(ad+'.png'); return {str(i):c for i,c in y.items()}
im,d=cerceve(B); im.save('m-beyaz.png')
json.dump({'m-gri':kart('m-gri',gri+[(12,)*3,(56,)*3,(120,)*3,(200,)*3,(232,)*3,(248,)*3]),'m-renk':kart('m-renk',renk)},open('m-kart.json','w'))
