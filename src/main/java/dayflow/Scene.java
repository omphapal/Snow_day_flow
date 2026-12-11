package dayflow;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.InputStream;
import java.util.*;
import javax.imageio.ImageIO;

/** Layered 2.5D winter renderer: cached art, low-resolution additive light (aurora, fog, glow) and pooled snow. Device pixels. */
final class Scene {
    static final int CAP=480;
    record P(int scene,String quality,boolean snow,int density,int speed,int size,int wind,int fog,int parallax,int light,int aurora,boolean stars,int bright,int sat,int contrast,int react,String viz,int tempo){
        static P of(State s){int sc;try{sc=Math.clamp(Integer.parseInt(s.get("scene","3")),0,4);}catch(NumberFormatException e){sc=3;}
            return new P(sc,s.get("quality","Balanced"),Winter.flag(s,"winter.snow",true),Winter.bound(s,"winter.density",170,0,CAP),Winter.bound(s,"winter.speed",45,0,100),Winter.bound(s,"winter.size",60,15,100),Winter.bound(s,"winter.wind",20,-100,100),Winter.bound(s,"winter.fog",30,0,80),Winter.bound(s,"winter.parallax",35,0,100),Winter.bound(s,"winter.light",24,0,60),Winter.flag(s,"winter.aurora",true)?Winter.bound(s,"winter.auroraPower",60,0,100):0,Winter.flag(s,"winter.stars",true),Winter.bound(s,"winter.bright",100,50,160),Winter.bound(s,"winter.sat",100,0,180),Winter.bound(s,"winter.contrast",100,60,150),Winter.flag(s,"winter.reactive",true)?Winter.bound(s,"winter.react",70,0,100):0,s.get("winter.viz","Snowfall"),Winter.bound(s,"winter.tempo",100,20,200));}
        int fps(boolean battery){if(battery&&!quality.equals("Still"))return 12;return switch(quality){case "Still"->0;case "Eco"->12;case "Cinematic"->30;default->22;};}
        boolean sameArt(P o){return o!=null&&scene==o.scene&&bright==o.bright&&sat==o.sat&&contrast==o.contrast&&light==o.light;}
    }
    private volatile P params;private volatile BufferedImage custom;private P built;private BufferedImage builtCustom;
    private int W,H,lw,lh;private int[] bg,fg,amb,back;private BufferedImage backImg;private int fgTop;
    private float[] lr,lg,lb,noise;private double ox,oy,ratio;private double lastT=-1,lastAmb=-9,sim;private final Random rnd=new Random(701);
    private final float[] x=new float[CAP],y=new float[CAP],z=new float[CAP],ph=new float[CAP];private final BufferedImage[] flakes=new BufferedImage[40];
    private double meteorAt=6,meteorX,meteorY;private final float[] bandSmooth=new float[32];private double beat,avg;
    private volatile int[] blur;private volatile int blurW,blurH;volatile int revision;volatile double lookX,lookY;private double camX;
    Scene(){for(int i=0;i<CAP;i++){x[i]=rnd.nextFloat();y[i]=rnd.nextFloat();z[i]=(float)Math.pow(rnd.nextFloat(),1.6)*.9f+.1f;ph[i]=rnd.nextFloat()*6.28f;}
        for(int s=1;s<40;s++){BufferedImage b=new BufferedImage(s,s,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();int a=s<5?235:s<10?205:s<18?150:80;g.setPaint(new RadialGradientPaint(s/2f,s/2f,Math.max(1,s/2f),new float[]{0,.4f,1},new Color[]{new Color(255,255,255,a),new Color(232,243,255,a*2/3),new Color(215,235,255,0)}));g.fillRect(0,0,s,s);g.dispose();flakes[s]=b;}
        noise=new float[128*64];float[] seed=new float[noise.length];for(int i=0;i<seed.length;i++)seed[i]=rnd.nextFloat();for(int o=0;o<4;o++){int cell=32>>o;float amp=1f/(1<<o)/1.875f;for(int j=0;j<64;j++)for(int i=0;i<128;i++){int i0=i/cell,j0=j/cell;float fx=smooth((i%cell)/(float)cell),fy=smooth((j%cell)/(float)cell);int nx=128/cell,ny=64/cell;float a=seed[(j0%ny)*128+i0%nx],b=seed[(j0%ny)*128+(i0+1)%nx],c=seed[((j0+1)%ny)*128+i0%nx],d=seed[((j0+1)%ny)*128+(i0+1)%nx];noise[j*128+i]+=amp*((a+(b-a)*fx)+((c+(d-c)*fx)-(a+(b-a)*fx))*fy);}}}
    static float smooth(float t){return t*t*(3-2*t);}
    static double ss(double a,double b,double v){double t=Math.clamp((v-a)/(b-a),0.0,1.0);return t*t*(3-2*t);}
    void configure(State s){params=P.of(s);lastAmb=-9;}
    void custom(BufferedImage b){custom=b;}
    P params(){return params;}
    private static BufferedImage res(String n){try(InputStream in=Scene.class.getResourceAsStream("/art/"+n)){return in==null?null:ImageIO.read(in);}catch(Exception e){return null;}}
    private int[] fit(BufferedImage src,boolean alpha){BufferedImage b=new BufferedImage(W,H,alpha?BufferedImage.TYPE_INT_ARGB:BufferedImage.TYPE_INT_RGB);ratio=Math.max(W/(double)src.getWidth(),H/(double)src.getHeight())*1.014;ox=(W-src.getWidth()*ratio)/2;oy=(H-src.getHeight()*ratio)*.25;Graphics2D g=b.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(src,new AffineTransform(ratio,0,0,ratio,ox,oy),null);g.dispose();return ((DataBufferInt)b.getRaster().getDataBuffer()).getData();}
    private void grade(int[] px,P p){float br=p.bright/100f*(1+(p.light-24)/240f),ct=p.contrast/100f,st=p.sat/100f;if(br==1&&ct==1&&st==1)return;for(int i=0;i<px.length;i++){int c=px[i];float r=c>>16&255,g=c>>8&255,b=c&255,l=r*.3f+g*.59f+b*.11f;r=((l+(r-l)*st)-90)*ct+90;g=((l+(g-l)*st)-90)*ct+90;b=((l+(b-l)*st)-90)*ct+90;px[i]=c&0xff000000|clip(r*br)<<16|clip(g*br)<<8|clip(b*br);}}
    private static int clip(float v){return v<0?0:v>255?255:(int)v;}
    private void build(int w,int h,P p){W=w;H=h;BufferedImage src=p.scene==3?res("winter-bg.jpg"):p.scene==4?(custom!=null?custom:Winter.ART):World.still(p.scene,false);if(src==null)src=Winter.ART;BufferedImage front=p.scene==3?res("winter-fg.png"):null;
        bg=fit(src,false);grade(bg,p);fg=null;if(front!=null){fg=fit(front,true);grade(fg,p);fgTop=0;find:for(int i=0;i<H;i++)for(int j=0;j<W;j++)if((fg[i*W+j]>>>24)>8){fgTop=i;break find;}}
        amb=new int[W*H];backImg=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);back=((DataBufferInt)backImg.getRaster().getDataBuffer()).getData();lw=W/8+2;lh=H/8+2;lr=new float[lw*lh];lg=new float[lw*lh];lb=new float[lw*lh];built=p;builtCustom=custom;lastAmb=-9;ambient(0,p,AudioDSP.Levels.ZERO);makeBlur();}
    private void makeBlur(){int q=6,bw=W/q,bh=H/q;int[] o=new int[bw*bh];for(int j=0;j<bh;j++)for(int i=0;i<bw;i++){int r=0,g=0,b=0;for(int k=0;k<9;k++){int c=amb[(j*q+k/3*2)*W+i*q+k%3*2];r+=c>>16&255;g+=c>>8&255;b+=c&255;}o[j*bw+i]=r/9<<16|g/9<<8|b/9;}
        for(int pass=0;pass<3;pass++){o=box(o,bw,bh,4);}blurW=bw;blurH=bh;blur=o;revision++;}
    private static int[] box(int[] a,int w,int h,int r){for(int d=0;d<2;d++){int[] o=new int[a.length];int n=d==0?w:h,m=d==0?h:w;for(int k=0;k<m;k++)for(int i=0;i<n;i++){int R=0,G=0,B=0;for(int t=-r;t<=r;t++){int u=Math.clamp(i+t,0,n-1);int c=d==0?a[k*w+u]:a[u*w+k];R+=c>>16&255;G+=c>>8&255;B+=c&255;}int v=R/(2*r+1)<<16|G/(2*r+1)<<8|B/(2*r+1);if(d==0)o[k*w+i]=v;else o[i*w+k]=v;}a=o;}return a;}
    /** Blurred backdrop colour at a screen device pixel, used by the glass material. */
    int backdrop(double sx,double sy){int[] b=blur;if(b==null)return 0x8098b0;int bw=blurW,bh=blurH;double u=Math.clamp(sx/6-.5,0.0,bw-1.001),v=Math.clamp(sy/6-.5,0.0,bh-1.001);int i=(int)u,j=(int)v;double fx=u-i,fy=v-j;int a=b[j*bw+i],c=b[j*bw+i+1],d=b[(j+1)*bw+i],e=b[(j+1)*bw+i+1];int out=0;for(int s=16;s>=0;s-=8){double t=(a>>s&255)*(1-fx)+(c>>s&255)*fx,m=(d>>s&255)*(1-fx)+(e>>s&255)*fx;out|=(int)(t*(1-fy)+m*fy)<<s;}return out;}

    private void ambient(double t,P p,AudioDSP.Levels au){
        System.arraycopy(bg,0,amb,0,bg.length);Arrays.fill(lr,0);Arrays.fill(lg,0);Arrays.fill(lb,0);double react=p.react/100.0,mid=au.mid()*react*(p.viz.equals("Aurora waves")?3:1.1);
        if(p.aurora>0&&p.scene>=3)for(int k=0;k<3;k++)for(int i=0;i<lw;i++){double u=i/(double)lw;double base=.245+.075*k+.055*Math.sin(u*5+t*.11+k*2.1)+.022*Math.sin(u*13-t*.19+k)+.02*mid*Math.sin(u*21+t*1.3);double ray=.5+.28*Math.sin(u*46+6*Math.sin(u*4+t*.09)+t*.3*(k+1))+.22*Math.sin(u*97-t*.42+k*3);double env=ss(.30,.56,u)*(.55+.45*Math.sin(u*4.2+t*.07+k*1.7))*(1-k*.18);double I=p.aurora/100.0*ray*env*(1+mid)*150;if(I<=.5)continue;
            for(int j=0;j<lh*6/10;j++){double d=base-j/(double)lh;double a=d>0?Math.exp(-d/.105):Math.exp(d/.016);a*=I;if(a<.3)continue;double m=Math.clamp(d/.22,0.0,1.0);int q=j*lw+i;lr[q]+=a*(.22+.36*m);lg[q]+=a*(1.0-.62*m);lb[q]+=a*(.72+.28*m);}}
        double pulse=.75+.15*Math.sin(t*.55)+Math.min(1,beat)*react*(p.viz.equals("Lighting")?1.5:.5);
        if(p.scene==3){double mx=(555*ratio+ox)/8,my=(125*ratio+oy)/8,rr=330*ratio/8;for(int j=0;j<Math.min(lh,(int)(my+rr*1.5));j++)for(int i=Math.max(0,(int)(mx-rr*1.6));i<Math.min(lw,mx+rr*1.6);i++){double d=((i-mx)*(i-mx)+(j-my)*(j-my))/(rr*rr);double a=Math.exp(-d*2.4)*26*pulse*(.5+p.light/48.0);int q=j*lw+i;lr[q]+=a;lg[q]+=a*.52;lb[q]+=a*.25;}}
        fogLayer(t,p,.62,.95);add(amb,0,H);
        if(fg!=null){int dx=(int)Math.round(camX*p.parallax/100.0*7);for(int j=fgTop;j<H;j++){int row=j*W;for(int i=0;i<W;i++){int s=i-dx;if(s<0||s>=W)s=s<0?0:W-1;int c=fg[row+s],a=c>>>24;if(a==0)continue;if(a>250){amb[row+i]=c;continue;}int d=amb[row+i],n=255-a;amb[row+i]=((c>>16&255)*a+(d>>16&255)*n)/255<<16|((c>>8&255)*a+(d>>8&255)*n)/255<<8|((c&255)*a+(d&255)*n)/255;}}
            Arrays.fill(lr,0);Arrays.fill(lg,0);Arrays.fill(lb,0);fogLayer(t*1.4+40,p,.80,.55);add(amb,(int)(H*.78),H);}
    }
    private void fogLayer(double t,P p,double from,double power){if(p.fog==0)return;for(int j=(int)(lh*from);j<lh;j++){double v=j/(double)lh,env=ss(from,1,v)*p.fog/80.0*power*105;for(int i=0;i<lw;i++){double u=i/(double)lw*70-t*1.6*(1+p.wind/120.0);float n=noise(u,v*46+Math.sin(t*.05)*2);double a=env*Math.max(0,n-.28)*1.35;int q=j*lw+i;lr[q]+=a*.80;lg[q]+=a*.90;lb[q]+=a;}}}
    private float noise(double u,double v){int i=(int)Math.floor(u),j=(int)Math.floor(v);float fx=(float)(u-i),fy=(float)(v-j);float a=noise[(j&63)*128+(i&127)],b=noise[(j&63)*128+(i+1&127)],c=noise[(j+1&63)*128+(i&127)],d=noise[(j+1&63)*128+(i+1&127)];return (a+(b-a)*fx)*(1-fy)+(c+(d-c)*fx)*fy;}
    private void add(int[] d,int y0,int y1){int[] R=new int[lw],Gg=new int[lw],B=new int[lw];for(int yy=y0;yy<y1;yy++){int j=yy>>3;float fy=(yy&7)/8f;int max=0;for(int i=0;i<lw;i++){int a=j*lw+i,b=a+lw;R[i]=(int)((lr[a]+(lr[b]-lr[a])*fy)*32);Gg[i]=(int)((lg[a]+(lg[b]-lg[a])*fy)*32);B[i]=(int)((lb[a]+(lb[b]-lb[a])*fy)*32);max=Math.max(max,Math.max(R[i],Math.max(Gg[i],B[i])));}if(max<32)continue;int o=yy*W;for(int xx=0;xx<W;xx++){int i=xx>>3,f=xx&7,e=8-f;int r=R[i]*e+R[i+1]*f>>8,g=Gg[i]*e+Gg[i+1]*f>>8,b=B[i]*e+B[i+1]*f>>8;if((r|g|b)==0)continue;int c=d[o+xx];r+=c>>16&255;g+=c>>8&255;b+=c&255;d[o+xx]=(r>255?255:r)<<16|(g>255?255:g)<<8|(b>255?255:b);}}}

    /** Renders one frame. Single render thread only. */
    BufferedImage frame(int w,int h,double now,AudioDSP.Levels au,float[] bands){
        P p=params;if(w!=W||h!=H||!p.sameArt(built)||(p.scene==4&&builtCustom!=custom))build(w,h,p);
        double dt=lastT<0?0:Math.clamp(now-lastT,0.0,.12)*p.tempo/100.0;lastT=now;sim+=dt;boolean still=p.quality.equals("Still");double react=p.react/100.0;
        avg+=(au.bass()-avg)*.06;beat=Math.max(beat*Math.exp(-dt*4),au.bass()>.12&&au.bass()>avg*1.35?1:0);for(int i=0;i<32;i++)bandSmooth[i]+=((bands==null?0:bands[i])-bandSmooth[i])*.35f;
        camX+=(Math.sin(sim*.13)*.6+lookX*.4-camX)*.04;double rate=p.quality.equals("Cinematic")?.1:.14;
        if(now-lastAmb>rate){ambient(still?0:sim,p,au);lastAmb=now;}
        System.arraycopy(amb,0,back,0,back.length);if(still)return backImg;
        Graphics2D g=backImg.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);double k=H/1080.0;
        if(p.stars&&p.scene>=3){Random r=new Random(5);for(int i=0;i<46;i++){double sx=r.nextDouble()*W,sy=r.nextDouble()*H*.36,tw=Math.sin(sim*(.5+r.nextDouble()*1.4)+i*2.4);if(tw<.35)continue;int a=(int)((tw-.35)*230);g.setColor(new Color(226,240,255,a));double s=(1+r.nextDouble()*1.6)*k;g.fill(new Ellipse2D.Double(sx-s/2,sy-s/2,s,s));if(i%9==0){g.setColor(new Color(226,240,255,a/3));g.fill(new Ellipse2D.Double(sx-s*4,sy-.4*k,s*8,.8*k));g.fill(new Ellipse2D.Double(sx-.4*k,sy-s*4,.8*k,s*8));}}meteor(g,k);}
        visualizer(g,p,k,react,au);
        if(p.snow){double bass=au.bass()*react,pace=p.speed/45.0,gust=p.wind/100.0+.25*Math.sin(sim*.21)+.12*Math.sin(sim*.77);int n=(int)Math.min(CAP,p.density*(1+bass*.9));if(p.quality.equals("Eco"))n=Math.min(n,90);double sz=p.size/60.0*k;for(int i=0;i<n;i++){double d=z[i];y[i]=(float)((y[i]+dt*(.028+.11*d)*pace*(1+bass*1.5))%1);x[i]=(float)(((x[i]+dt*(gust*.055*(.35+d)+Math.sin(sim*.9+ph[i])*.010))%1+1)%1);int s=Math.clamp(Math.round((2.2+d*d*(d>.9?24:11))*sz*(1+bass*.25)),1,39);g.drawImage(flakes[s],(int)(x[i]*(W+60)-30+camX*d*9*p.parallax/50),(int)(y[i]*(H+60)-30),null);}}
        if(react>0&&au.treble()>.06){int n=(int)Math.min(26,au.treble()*react*(p.viz.equals("Ice crystals")?70:24));for(int i=0;i<n;i++){double cx=rnd.nextDouble()*W,cy=rnd.nextDouble()*H*.75,s=(3+rnd.nextDouble()*5)*k;g.setColor(new Color(235,247,255,60+rnd.nextInt(60)));g.setStroke(new BasicStroke((float)k));for(int q=0;q<3;q++){double an=q*Math.PI/3;g.draw(new Line2D.Double(cx-Math.cos(an)*s,cy-Math.sin(an)*s,cx+Math.cos(an)*s,cy+Math.sin(an)*s));}}}
        g.dispose();return backImg;
    }
    private void meteor(Graphics2D g,double k){if(sim>meteorAt+1.1){meteorAt=sim+9+rnd.nextDouble()*14;meteorX=W*(.62+rnd.nextDouble()*.38);meteorY=H*(.02+rnd.nextDouble()*.14);}double q=sim-meteorAt;if(q<0||q>1)return;double hx=meteorX-q*W*.20,hy=meteorY+q*H*.15,len=170*k*Math.sin(Math.PI*q);if(len<4)return;double tx=hx+len*.83,ty=hy-len*.42;g.setPaint(new GradientPaint((float)hx,(float)hy,new Color(255,255,255,(int)(230*Math.sin(Math.PI*q))),(float)tx,(float)ty,new Color(170,215,255,0)));g.setStroke(new BasicStroke((float)(2*k),BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(new Line2D.Double(hx,hy,tx,ty));}
    private void visualizer(Graphics2D g,P p,double k,double react,AudioDSP.Levels au){if(react==0||au.rms()<.004&&bandSmooth[8]<.01)return;switch(p.viz){
        case "Moon halo"->{double mx=555*ratio+ox,my=125*ratio+oy,rr=158*ratio;g.setStroke(new BasicStroke((float)(3*k),BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));for(int i=0;i<64;i++){float v=bandSmooth[i<32?i:63-i];double a=Math.PI/2+i*Math.PI*2/64,l=(3+v*74*react)*k;g.setColor(new Color(255,196,140,60+(int)(130*Math.min(1,v))));g.draw(new Line2D.Double(mx+Math.cos(a)*rr,my+Math.sin(a)*rr,mx+Math.cos(a)*(rr+l),my+Math.sin(a)*(rr+l)));}}
        case "Spectrum"->{double bw=W*.36/32,x0=W*.32;for(int i=0;i<32;i++){double l=(2+bandSmooth[i]*110*react)*k;g.setColor(new Color(205,235,255,130));g.fill(new RoundRectangle2D.Double(x0+i*bw,H*.86-l,bw*.6,l,6*k,6*k));}}
        case "Liquid waves"->{for(int l=0;l<3;l++){Path2D q=new Path2D.Double();q.moveTo(0,H);for(int i=0;i<=48;i++){float v=bandSmooth[Math.min(31,Math.abs(i-24)*31/24)];q.lineTo(W*i/48.0,H*(.90+l*.02)-v*120*k*react-Math.sin(i*.4+sim*(1+l*.4)+l)*10*k);}q.lineTo(W,H);q.closePath();g.setColor(new Color(150+l*25,215,250,34));g.fill(q);}}
        case "Particles"->{for(int i=0;i<60;i++){double life=(sim*.22*(1+au.rms()*2)+ph[i])%1,px=W*(.05+.45*x[i])+Math.sin(sim+ph[i])*14*k,py=H*(.95-life*.55);int a=(int)(190*Math.sin(Math.PI*life)*Math.min(1,au.rms()*4*react));if(a<4)continue;double s=(2+z[i]*3)*k;g.setColor(new Color(255,185,120,a));g.fill(new Ellipse2D.Double(px,py,s,s));}}
        default->{}}}
}
