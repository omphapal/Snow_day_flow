import cv2, numpy as np, sys
src,out=sys.argv[1],sys.argv[2]
im=cv2.imread(src); H,W=im.shape[:2]; rng=np.random.default_rng(7)
wolf=np.array([(945,183),(962,250),(1000,300),(1030,360),(1112,412),(1108,445),(1080,468),(1000,470),(955,500),(945,560),(930,620),(890,690),(840,740),(800,780),(778,850),(778,960),(792,1060),(880,1092),(880,1112),(700,1100),(500,1140),(470,1170),(400,1170),(358,1120),(375,1060),(392,1030),(368,930),(375,850),(420,760),(475,650),(540,570),(620,480),(700,400),(790,290),(870,250)])
rock=np.array([(0,985),(100,985),(210,1045),(340,1085),(500,1090),(880,1105),(1045,1158),(1050,1240),(1250,1236),(1400,1285),(1440,1341),(0,1341)])
poly=np.zeros((H,W),np.uint8); cv2.fillPoly(poly,[wolf],255); cv2.fillPoly(poly,[rock],255)
k=lambda n:cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(n,n))
m=np.full((H,W),cv2.GC_BGD,np.uint8); m[cv2.dilate(poly,k(37))>0]=cv2.GC_PR_BGD; m[poly>0]=cv2.GC_PR_FGD; m[cv2.erode(poly,k(45))>0]=cv2.GC_FGD
cv2.grabCut(im,m,None,np.zeros((1,65)),np.zeros((1,65)),5,cv2.GC_INIT_WITH_MASK)
fg=((m==1)|(m==3)).astype(np.uint8)*255
fg=cv2.morphologyEx(fg,cv2.MORPH_CLOSE,k(9)); n,l,st,_=cv2.connectedComponentsWithStats(fg); fg=np.where(l==1+np.argmax(st[1:,4]),255,0).astype(np.uint8)
fg=cv2.bitwise_or(fg,cv2.erode(poly,k(25)))
a=cv2.GaussianBlur(fg,(0,0),1.6).astype(np.float32)/255
f=im.astype(np.float32)/255
def fbm(h,w,base,oct=5,ax=1.0):
    o=np.zeros((h,w),np.float32);amp=1;t=0
    for i in range(oct):
        n=rng.random((max(2,int(h/base*2**i))+2,max(2,int(w/base/ax*2**i))+2)).astype(np.float32)
        o+=amp*cv2.resize(n,(w,h),interpolation=cv2.INTER_CUBIC);t+=amp;amp*=.5
    return o/t
yy,xx=np.mgrid[0:H,0:W].astype(np.float32)
mk=cv2.dilate(fg,k(9)).astype(np.float32)/255
num=cv2.GaussianBlur(f*(1-mk)[...,None],(0,0),14);den=cv2.GaussianBlur(1-mk,(0,0),14)[...,None]
f0=f;f=np.where((mk>0)[...,None]&(den>1e-3),num/np.maximum(den,1e-3),f)
# lift + icy grade for sky
sky=np.power(f,.74); lum=sky.mean(2,keepdims=True)
warm=np.clip((sky[...,2:3]-sky[...,0:1])*4,0,1)
ice=np.concatenate([lum*1.36+.05,lum*1.10+.025,lum*.86+.01],2)
sky=sky*warm*1.1+(sky*.35+ice*.65)*(1-warm)
# nebula & distant galaxy (upper right)
n1=fbm(H,W,420);n2=fbm(H,W,300);mask=np.exp(-(((xx-1500)*.35+(yy-260)*.94)/230)**2)*np.clip((xx-800)/500,0,1)
d=np.clip((n1-.42)*3.2,0,1)[...,None]*mask[...,None]; e=np.clip((n2-.45)*3,0,1)[...,None]*mask[...,None]
sky+=d*np.array([.42,.25,.20])*.75+e*np.array([.34,.30,.10])*.5+(d*e)*np.array([.25,.22,.42])*.6
gx,gy=1690,215; c,s=np.cos(-.5),np.sin(-.5);u=(xx-gx)*c+(yy-gy)*s;v=(-(xx-gx)*s+(yy-gy)*c)*2.7;r=np.hypot(u,v);th=np.arctan2(v,u)
gal=np.exp(-r/48)*(.55+.45*np.cos(2*th-r/13))+1.1*np.exp(-(r/11)**2)
sky+=gal[...,None]*np.array([.75,.62,.60])*.8
for _ in range(700):
    x,y=rng.integers(0,W),int(abs(rng.normal(0,380)));b=rng.random()**3
    if y<800: cv2.circle(sky,(int(x),y),1,tuple(float(q) for q in np.minimum(1,sky[y,x]+b*.85)),-1,cv2.LINE_AA)
# mountains
def ridge(base,amp,seed,rough):
    q=np.random.default_rng(seed);y=np.zeros(W)
    for i in range(8):
        p=q.random(int(3*2**i)+3);y+=(1-np.abs(np.interp(np.linspace(0,len(p)-1.01,W),range(len(p)),p)*2-1))*rough**i
    y=(y-y.min())/(y.max()-y.min());return base-amp*y
for base,amp,seed,tint,fog,mix in[(1010,400,21,.80,.50,.62),(1120,330,33,.95,.35,.85)]:
    rl=ridge(base,amp,seed,.52); rl=rl+np.interp(np.arange(W),[0,900,1250,W],[230,160,10,-20])
    dep=yy-rl[None,:]; inside=np.clip(dep/1.5,0,1)
    wp=fbm(H,W,120,6)-.5; hgt=fbm(H,W,150,6)+np.abs(np.sin(xx/43+wp*9+dep/95))*.12
    sh=np.clip((hgt-np.roll(hgt,(6,9),(0,1)))*5+.5,0,1)
    snow=np.clip(sh*1.5-.18-np.clip(dep/620,0,.5),0,1)
    col=(np.array([.40,.29,.20])*(1-snow)[...,None]+np.array([.95,.84,.74])*snow[...,None])*tint
    fg_=np.clip(dep/330,0,1)[...,None]**1.3; mist=np.array([.56,.43,.33])
    col=col*(1-fg_*(.45+fog))+mist*fg_*(.45+fog); col=np.minimum(col,1)
    al=(inside*mix)[...,None]; sky=sky*(1-al)+col*al
# forest
for base,hmax,seed,col,al0 in[(1175,120,4,(.36,.27,.19),.85),(1265,190,9,(.20,.145,.10),.97)]:
    q=np.random.default_rng(seed);lay=np.zeros((H,W),np.float32)
    x=880
    while x<W+40:
        h=hmax*(.45+.55*q.random());b=base+q.integers(-12,18);w=h*.23
        for t in range(9):
            yt=b-h+h*t/9; ww=w*(t+1.2)/9
            cv2.fillPoly(lay,[np.int32([(x,yt-h/13),(x-ww,yt+h/7),(x-ww*.3,yt+h/9),(x+ww*.3,yt+h/9),(x+ww,yt+h/7)])],1,cv2.LINE_AA)
        x+=q.integers(int(hmax*.10),int(hmax*.30))
    lay=np.maximum(lay,(yy>base-8)*(xx>880)); 
    lay=cv2.GaussianBlur(lay,(0,0),1.1 if base<1200 else .8); snowt=cv2.GaussianBlur(np.clip(lay-np.roll(lay,(7,4),(0,1)),0,1),(0,0),2.2)*.45*(fbm(H,W,40,3)+.1)
    c3=np.array(col)+snowt[...,None]*np.array([.75,.70,.66]); fogv=np.clip((yy-(base-hmax))/(hmax*1.2),0,1)[...,None]*.72
    c3=c3*(1-fogv)+np.array([.58,.46,.37])*fogv
    al=(lay*al0*np.clip((xx-860)/160,0,1))[...,None]; sky=sky*(1-al)+c3*al
mist=(np.clip((yy-780)/450,0,1)*np.clip(fbm(H,W,380,5,2.2)-.25,0,1)*.62)[...,None]; sky=sky*(1-mist)+np.array([.82,.70,.60])*mist
# foreground grade, icy fill + snow caps
fgc=np.power(f0,.76); L=fgc.mean(2,keepdims=True); w2=np.clip((fgc[...,2:3]-fgc[...,0:1])*3.2,0,1)
fgc=fgc*(.55+.5*w2)+np.concatenate([L*1.25,L*1.06,L*.88],2)*(.45*(1-w2)); fgc=fgc*1.12
rm=np.zeros((H,W),np.uint8);cv2.fillPoly(rm,[rock],255);wm=np.zeros((H,W),np.uint8);cv2.fillPoly(wm,[wolf],255);wm=cv2.dilate(wm,k(15))
rockm=cv2.GaussianBlur(((rm>0)&(wm==0)).astype(np.float32),(0,0),3)
g=cv2.GaussianBlur(L[...,0],(0,0),2); edge=np.clip((np.roll(g,-4,0)*-1+g)*9,0,1); nn=fbm(H,W,60,5)
topd=np.zeros((H,W),np.float32); acc=np.zeros(W)
for y in range(H): acc=np.where(fg[y]>0,acc+1,0); topd[y]=acc
cap=np.clip(1.15-topd/(14+75*nn),0,1)*rockm; sn=np.clip(cap+edge*.55*rockm*(nn>.42)+np.clip((nn-.62)*3,0,.22)*rockm,0,1)[...,None]
fgc=fgc*(1-sn*.88)+np.array([.97,.90,.83])*sn*.88*(.62+.38*nn[...,None])
dist=cv2.distanceTransform((a>.5).astype(np.uint8),cv2.DIST_L2,5); rim=(np.exp(-dist/5)*(a>.4)*np.clip((xx-780)/120,0,1)*np.clip((760-yy)/200,0,1))[...,None]
fgc=fgc+rim*np.array([.36,.27,.18])*.6
fw,fh=2048,1341
sky=np.clip(sky,0,1);fgc=np.clip(fgc,0,1)
cv2.imwrite(out+'/bg.jpg',(sky*255).astype(np.uint8),[1,91])
cv2.imwrite(out+'/fg.png',np.dstack([(fgc*255).astype(np.uint8),(a*255).astype(np.uint8)]),[16,9])
comp=sky*(1-a[...,None])+fgc*a[...,None]; cv2.imwrite(out+'/comp.jpg',cv2.resize((comp*255).astype(np.uint8),(1280,838)))
