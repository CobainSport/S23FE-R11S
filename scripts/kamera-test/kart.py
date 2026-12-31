# Kamera testi icin monitorde acilan iki sabit sahne (2560x1440). Koselerdeki kareler olcumde hizalama icin.
from PIL import Image,ImageDraw,ImageFont
import math
W,H=2560,1440
def font(n):
    for p in('/usr/share/fonts/noto/NotoSans-Regular.ttf','/usr/share/fonts/TTF/DejaVuSans.ttf'):
        try: return ImageFont.truetype(p,n)
        except OSError: pass
    return ImageFont.load_default(n)
def zemin(g):
    im=Image.new('RGB',(W,H),(g,)*3); d=ImageDraw.Draw(im)
    for x,y in((30,30),(W-130,30),(30,H-130),(W-130,H-130)):
        d.rectangle((x-15,y-15,x+115,y+115),fill='white'); d.rectangle((x,y,x+100,y+100),fill='black'); d.rectangle((x+35,y+35,x+65,y+65),fill='white')
    return im,d
CC=[(115,82,68),(194,150,130),(98,122,157),(87,108,67),(133,128,177),(103,189,170),(214,126,44),(80,91,166),(193,90,99),(94,60,108),(157,188,64),(224,163,46),
    (56,61,150),(70,148,73),(175,54,60),(231,199,31),(187,86,149),(8,133,161),(243,243,242),(200,200,200),(160,160,160),(122,122,121),(85,85,85),(52,52,52)]
# Kart 1: renk, gri basamak, netlik
im,d=zemin(118)
for i,c in enumerate(CC):
    x=220+(i%6)*200; y=180+(i//6)*200; d.rectangle((x,y,x+180,y+180),fill=c)
for i in range(21):
    v=round(i*255/20); x=220+i*101; d.rectangle((x,1080,x+100,1240),fill=(v,)*3)
cx,cy,r=1960,470,270; d.ellipse((cx-r,cy-r,cx+r,cy+r),fill='white')
for k in range(0,72,2):
    a,b=(k*2*math.pi/72,(k+1)*2*math.pi/72); d.polygon([(cx,cy)]+[(cx+r*math.cos(a+(b-a)*t/6),cy+r*math.sin(a+(b-a)*t/6)) for t in range(7)],fill='black')
y=790
for p in(12,8,6,4,3,2):
    for x in range(1500,2340,p*2): d.rectangle((x,y,x+p-1,y+30),fill='black')
    y+=40
im.save('kart1.png')
# Kart 2: arkadan isik; parlak pencere ile koyu alan ayni karede (HDR testi)
im,d=zemin(26)
d.rectangle((200,170,1240,1270),fill='white'); f=font(64)
for i,v in enumerate((254,250,245,235,220,200)):
    d.rectangle((260+(i%3)*320,230+(i//3)*500,540+(i%3)*320,670+(i//3)*500),fill=(v,)*3); d.text((300+(i%3)*320,400+(i//3)*500),str(v),fill=(v-14,)*3,font=f)
for i,v in enumerate((4,10,18,40,60,85)):
    x=1340+(i%3)*340; y=230+(i//3)*500; d.rectangle((x,y,x+300,y+440),fill=(v,)*3); d.text((x+40,y+170),str(v),fill=(v+16,)*3,font=f)
im.save('kart2.png')
