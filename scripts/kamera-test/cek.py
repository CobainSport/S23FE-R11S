# Kartlari monitorde acar, telefondan ceker, PC ayarlarini geri alir.
import dbus,subprocess as sp,time,re,sys,os
K='/home/cobainsport/android/kamera-test/'; OUT=sys.argv[1]; os.makedirs(OUT,exist_ok=True)
sh=lambda *a:sp.run(a,capture_output=True,text=True).stdout
adb=lambda c:sh('adb','shell',c)
def gamut():
    t=re.sub(r'\x1b\[[0-9;]*m','',sh('kscreen-doctor','-o')); m=re.search(r'SDR gamut wideness: (\d+)%',t); return int(m[1]) if m else None
nl=dbus.Interface(dbus.SessionBus().get_object('org.kde.KWin','/org/kde/KWin/NightLight'),'org.kde.KWin.NightLight')
liste=lambda:set(adb('ls /sdcard/DCIM/Camera').split())
eski=gamut(); print('eski renk yogunlugu',eski); cer=None; m=None
try:
    cer=nl.inhibit(); eski is not None and sh('kscreen-doctor','output.DP-3.sdrGamut.0'); time.sleep(1.5); print('test sirasinda yogunluk',gamut())
    adb('input tap 930 1766'); time.sleep(.8); adb('input tap 930 1766'); time.sleep(.8)
    for k in('kart1','kart2'):
        m=sp.Popen(['mpv','--no-config','--fs','--vo=gpu','--target-colorspace-hint=no','--cursor-autohide=always','--image-display-duration=inf','--osd-level=0','--really-quiet',K+k+'.png'],stdout=sp.DEVNULL,stderr=sp.DEVNULL)
        time.sleep(6)
        open(f'{OUT}/{k}-ekran.png','wb').write(sp.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
        for n in range(3):
            once=liste(); adb('input tap 540 1976')
            for _ in range(24):
                time.sleep(.5); yeni={f for f in liste()-once if f.endswith('.jpg')}
                if yeni: break
            for f in yeni: sh('adb','pull','/sdcard/DCIM/Camera/'+f,f'{OUT}/{k}-{n+1}.jpg'); print(k,n+1,f)
            if not yeni: print(k,n+1,'KARE YOK')
            time.sleep(1)
        m.terminate(); m.wait(); m=None
finally:
    if m: m.terminate()
    if eski is not None: sh('kscreen-doctor',f'output.DP-3.sdrGamut.{eski}')
    if cer is not None: nl.uninhibit(cer)
    adb('input tap 930 1766'); time.sleep(1); print('geri alindi: yogunluk',gamut())
