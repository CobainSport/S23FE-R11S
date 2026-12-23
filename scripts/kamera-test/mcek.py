import dbus,subprocess as sp,time,re,sys,os
import signal; signal.signal(signal.SIGTERM,lambda *a:sys.exit(1))  # yarida kesilirse de ayarlar geri alinsin
K='/home/cobainsport/android/kamera-test/'; OUT=sys.argv[1]; os.makedirs(OUT,exist_ok=True)
sh=lambda *a:sp.run(a,capture_output=True,text=True).stdout
adb=lambda c:sh('adb','shell',c)
def durum():
    t=re.sub(r'\x1b\[[0-9;]*m','',sh('kscreen-doctor','-o')); return {'hdr':re.search(r'HDR: (\w+)',t)[1],'wcg':re.search(r'Wide Color Gamut: (\w+)',t)[1],'gamut':(re.search(r'SDR gamut wideness: (\d+)%',t) or [0,None])[1],'parlaklik':re.search(r'Brightness control: .*?set to (\d+)%',t)[1]}
kd=lambda *a:sh('kscreen-doctor',*['output.DP-3.'+x for x in a])
nl=dbus.Interface(dbus.SessionBus().get_object('org.kde.KWin','/org/kde/KWin/NightLight'),'org.kde.KWin.NightLight')
liste=lambda:set(adb('ls /sdcard/DCIM/Camera').split())
eski=durum(); print('once',eski,flush=True); cer=None; m=None; al=[]
def cek(mod,k,ad):
    global m
    m=sp.Popen(['mpv','--no-config','--fs','--vo=gpu','--target-colorspace-hint=no','--cursor-autohide=always','--image-display-duration=inf','--osd-level=0','--really-quiet',K+k+'.png'],stdout=sp.DEVNULL,stderr=sp.DEVNULL)
    time.sleep(3.5); once=liste(); adb('input tap 540 1976'); son=0
    for _ in range(20):
        time.sleep(.5); y={f for f in liste()-once if not f.startswith('.')}
        if len(y)>=2: break
    al.append((mod,ad,y)); print(mod,ad,sorted(y),flush=True); time.sleep(.7); m.terminate(); m.wait(); m=None
try:
    cer=nl.inhibit(); eski['gamut'] and kd('sdrGamut.0'); time.sleep(1.5); adb('input tap 930 1766'); time.sleep(.7); adb('input tap 930 1766')
    for mod in(sys.argv[2:] or('hdr','sdr')):
        if mod=='sdr' and durum()['hdr']=='enabled': kd('hdr.disable','wcg.disable'); time.sleep(5)
        print(mod,durum(),flush=True)
        for k,ad in(('m-beyaz','beyaz'),('m-gri','gri1'),('m-gri','gri2'),('m-renk','renk')): cek(mod,k,ad)
finally:
    if m: m.terminate()
    kd('hdr.enable' if eski['hdr']=='enabled' else 'hdr.disable','wcg.enable' if eski['wcg']=='enabled' else 'wcg.disable'); time.sleep(3)
    if eski['gamut']: kd('sdrGamut.'+eski['gamut'])
    kd('brightness.'+eski['parlaklik'])  # HDR kapatip acmak parlakligi %100 yapiyor
    if cer is not None: nl.uninhibit(cer)
    adb('input tap 930 1766'); time.sleep(1); print('sonra',durum(),flush=True)
for mod,ad,y in al:
    for f in y: sh('adb','pull','/sdcard/DCIM/Camera/'+f,f'{OUT}/{mod}-{ad}.{f.split(".")[-1]}')
