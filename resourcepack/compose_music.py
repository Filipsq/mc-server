"""Original procedural music for MCHosting. Regenerate with Python, numpy and soundfile."""
from pathlib import Path
import numpy as np
import soundfile as sf
import json

root = Path(__file__).parent / 'audio'
root.mkdir(exist_ok=True)
sr = 32000
rng = np.random.default_rng(128)
tau = 2*np.pi


def begin(seconds):
    global mix
    mix = np.zeros(round(sr*seconds))


def note(kind, start, key, dur, vol):
    offset = round(start*sr)
    t = np.arange(min(round(dur*sr),len(mix)-offset))/sr
    f = 440*2**((key-69)/12)
    p = tau*f*t
    a = min(.012,dur/4)
    if kind == 'bell':
        y = (np.sin(p+.9*np.sin(2*p)*np.exp(-15*t))+.22*np.sin(2.01*p)+.07*np.sin(4*p))*np.exp(-3.9*t)
    elif kind == 'pad':
        y = (.5*np.sin(.998*p)+.5*np.sin(1.002*p)+.12*np.sin(2*p))*np.sin(np.pi*t/dur)**.72
    elif kind == 'bass':
        y = np.tanh(1.55*np.sin(p)+.31*np.sin(2*p)+.21*np.sin(3*p))*np.exp(-1.5*t)
    elif kind == 'kick':
        a=.002
        y=np.tanh(2.1*np.sin(tau*(49*t+2.7*(1-np.exp(-43*t)))))*np.exp(-11*t)
    elif kind == 'lead':
        a=.003
        y=np.tanh(1.25*np.sin(p+1.6*np.sin(1.49*p)*np.exp(-8*t))+.45*np.sin(1.49*p))*np.exp(-7*t)
    else:
        a=.001
        noise=rng.standard_normal(len(t))
        y=np.diff(noise,prepend=0)*np.exp(-48*t) if kind=='hat' else (noise*.55+np.sin(195*tau*t))*np.exp(-18*t)
    env=np.minimum(t/a,1)*np.clip((dur-t)/.045,0,1)
    mix[offset:offset+len(t)] += y*env*vol


def export(name):
    mix[:640]*=np.linspace(0,1,640)
    mix[-3200:]*=np.linspace(1,0,3200)
    out=np.tanh(mix)
    out*=.82/max(abs(out))
    import threading
    from concurrent.futures import ThreadPoolExecutor
    # libsndfile's Vorbis encoder needs a larger stack on Windows.
    threading.stack_size(16*1024*1024)
    with ThreadPoolExecutor(max_workers=1) as pool:
        pool.submit(sf.write,root/(name+'.ogg'),out,sr,subtype='VORBIS').result()
    print(name,len(out)/sr,round(np.sqrt(np.mean(out*out)),3))


begin(48)
for bar in range(16):
    at=bar*3
    chord=[[50,57,61,66],[47,54,57,62],[43,50,59,66],[45,52,59,61]][bar%4]
    for k in chord:
        note('pad',at,k,3.1,.07)
    for pos in (0,1.875):
        note('bass',at+pos,chord[0]-12,.98,.17)
    for i,k in enumerate([1,2,3,2]):
        note('bell',at+i*.75,chord[k],1.2,.115)
        note('hat',at+i*.75+.41,0,.09,.019)
    motif=[[78,76,73],[74,73,69],[71,74,78],[76,73,69],[81,78,76],[74,78,73],[71,69,66],[69,73,74]][bar%8]
    if bar not in (3,7,11,15):
        for delay,k in zip([.385,1.15,2.25],motif):
            note('bell',at+delay,k,.95,.18)
            note('bell',at+delay+.335,k,.65,.039)
export('lobby')


def phonk(seconds,drop):
    begin(seconds)
    for bar in range(int(seconds/2)):
        at=bar*2
        bass=[38,36,34,33][bar%4]
        for j in [0,6,11]:
            note('kick',at+j/8,0,.39,.69 if drop else .36)
            note('bass',at+j/8,bass,.55,.44)
        for j in [4,12]:
            note('snare',at+j/8,0,.2,.26)
        for j in range(1,16,2):
            note('hat',at+j/8,0,.09,.08)
        for j,k in zip([0,3,5,8,10,13,14],[12,19,15,12,24,19,15]):
            note('lead',at+j/8,k+bass+(12 if drop else 0),.32,.30)
            note('lead',at+j/8+.17,k+bass+12,.22,.07)
    if drop:
        for i,k in enumerate([74,77,81,86]):
            note('bell',i*.052,k,1.45,.31)
        note('bass',0,33,.88,.4)
    export('sigma' if drop else 'roll')


phonk(8,False)
phonk(2,True)
sounds={f'music.{name}':{'sounds':[{'name':f'mchosting:music/{name}','stream':name=='lobby'}]}
        for name in ['lobby','roll','sigma']}
(root/'sounds.json').write_text(json.dumps(sounds,indent=2)+'\n',encoding='utf8')
