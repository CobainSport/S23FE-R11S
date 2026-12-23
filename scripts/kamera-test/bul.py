import numpy as np
# Kose isaretini tahminin cevresinde bulur (yari cozunurluk)
def ara(g,x,y,R=240):
    g=np.pad(g,300); x+=300; y+=300
    # isareti tahminin cevresinde arar: ortasi beyaz, cevresi siyah, disi beyaz halka
    yy,xx=np.mgrid[-42:43,-42:43]; m=np.maximum(abs(xx),abs(yy)); T=(m<7)/(m<7).sum()-1.0*((m>13)&(m<25))/((m>13)&(m<25)).sum()
    P=g[y-R-42:y+R+43,x-R-42:x+R+43]; F=np.fft.irfft2(np.fft.rfft2(P)*np.conj(np.fft.rfft2(T,P.shape)),P.shape)[:2*R+1,:2*R+1]
    j,i=np.unravel_index(F.argmax(),F.shape); return x-R+i-300,y-R+j-300
