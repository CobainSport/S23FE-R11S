# Aperture'da RAW cekimi acar/kapatir: raw.py true|false. Sonunda gercek durumu yazar.
import subprocess as sp,sys,re,time
adb=lambda c:sp.run(['adb','shell',c],capture_output=True,text=True).stdout
say=lambda s:[int(v) for v in re.findall(r'\d+',re.search(r'bounds="([^"]*)"',s)[1])]
def bak():
    adb('uiautomator dump /sdcard/Download/.u.xml'); n=re.findall(r'<node [^>]*>',adb('cat /sdcard/Download/.u.xml'))
    y=next((say(x) for x in n if 'text="Enable RAW image capture"' in x),None)
    if not y: return None
    s=[(re.search(r'checked="(\w+)"',x)[1],say(x)) for x in n if 'checkable="true"' in x and say(x)[3]>y[1]]
    return min(s,key=lambda k:abs((k[1][1]+k[1][3])/2-(y[1]+120)))
adb('input tap 152 1766'); time.sleep(1.5); adb('input tap 900 1536'); time.sleep(2)
for _ in range(6):
    d=bak()
    if d: break
    adb('input swipe 540 1700 540 700 300'); time.sleep(1)
assert d,'RAW ayari bulunamadi'
if d[0]!=sys.argv[1]: b=d[1]; adb(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}'); time.sleep(1); d=bak()
print('RAW',d[0]); adb('rm -f /sdcard/Download/.u.xml'); adb('input keyevent 4'); time.sleep(2)
