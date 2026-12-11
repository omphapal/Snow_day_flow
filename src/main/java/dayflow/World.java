package dayflow;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.imageio.ImageIO;
import java.nio.file.*;

/** Original procedural artwork. Static layers cached; moving particles bounded. */
public final class World {
    public static final String[] NAMES={"Afterglow / Neo Tokyo","Sakura Drift","Aurora Silence"};
    static final int W=1366,H=768;
    private BufferedImage background; private int scene=-1; private boolean daylight;
    final float[] px=new float[160],py=new float[160],speed=new float[160];
    public World(){Random r=new Random(793);for(int i=0;i<px.length;i++){px[i]=r.nextFloat()*W;py[i]=r.nextFloat()*H;speed[i]=.4f+r.nextFloat();}}
    static Color c(int rgb){return new Color(rgb);} static Color a(int rgb,int alpha){return new Color((rgb>>16)&255,(rgb>>8)&255,rgb&255,alpha);}
    static void gradient(Graphics2D g,int x,int y,int w,int h,int top,int bottom){g.setPaint(new GradientPaint(x,y,c(top),x,y+h,c(bottom)));g.fillRect(x,y,w,h);}
    static void poly(Graphics2D g,int rgb,int... pts){Path2D p=new Path2D.Float();p.moveTo(pts[0],pts[1]);for(int i=2;i<pts.length;i+=2)p.lineTo(pts[i],pts[i+1]);p.closePath();g.setColor(c(rgb));g.fill(p);}
    static void line(Graphics2D g,int rgb,int alpha,float width,int x1,int y1,int x2,int y2){g.setColor(a(rgb,alpha));g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.drawLine(x1,y1,x2,y2);}
    static void glow(Graphics2D g,float x,float y,float radius,int rgb,int alpha){g.setPaint(new RadialGradientPaint(x,y,radius,new float[]{0,.35f,1},new Color[]{a(rgb,alpha),a(rgb,alpha/3),a(rgb,0)}));g.fill(new Ellipse2D.Float(x-radius,y-radius,radius*2,radius*2));}
    static void stars(Graphics2D g,Random r,int n){for(int i=0;i<n;i++){int x=r.nextInt(W),y=r.nextInt(370),s=r.nextInt(3)==0?2:1;g.setColor(a(0xe0e5ff,60+r.nextInt(130)));g.fillOval(x,y,s,s);}}
    static void mountain(Graphics2D g,int color,int base,int height,long seed){Random r=new Random(seed);Path2D p=new Path2D.Float();p.moveTo(0,H);p.lineTo(0,base);for(int x=0;x<=W+20;x+=20){double wave=Math.sin(x*.008+seed)*.30+Math.sin(x*.021+seed)*.12; p.lineTo(x,base-height*(.40+wave+r.nextDouble()*.08));}p.lineTo(W,H);p.closePath();g.setColor(c(color));g.fill(p);}
    public static BufferedImage still(int index,boolean day){BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);Random r=new Random(110+index);if(index==0)city(g,r,day);else if(index==1)sakura(g,r,day);else aurora(g,r,day);g.dispose();return b;}
    static void city(Graphics2D g,Random r,boolean day){
        gradient(g,0,0,W,H,day?0x425f80:0x080f22,day?0xe2a3a4:0x544169);glow(g,1010,270,360,0xf5a190,90);glow(g,320,290,240,0x6c8cd0,80);
        for(int j=0;j<6;j++){int yy=70+j*37;g.setColor(a(0xbba8d5,12));g.fill(new Ellipse2D.Float(400+j*93,yy,560,32));}
        g.setColor(a(0xf9d9bc,160));g.fillOval(1050,95,76,76);
        for(int layer=0;layer<3;layer++){int floor=layer==0?487:layer==1?550:602;int x=-20;while(x<W){int bw=32+r.nextInt(layer==2?105:60),bh=60+r.nextInt(layer==2?290:170),y=floor-bh;int col=layer==0?0x34415e:layer==1?0x202d48:0x12233a;g.setColor(c(col));g.fillRect(x,y,bw,bh);g.setColor(a(0xa1a9d6,35));g.drawLine(x,y,x+bw,y);if(r.nextBoolean()){g.fillRect(x+bw/3,y-10,bw/3,10);line(g,0x7f8dad,90,1,x+bw/2,y-10,x+bw/2,y-25);}for(int xx=x+7;xx<x+bw-4;xx+=10)for(int yy=y+12;yy<floor-7;yy+=13){if(r.nextInt(5)<2){g.setColor(a(r.nextBoolean()?0xffcf97:0x77d7dc,60+r.nextInt(120)));g.fillRect(xx,yy,4,6);}}x+=bw+5+r.nextInt(12);}}
        // Street, elevated rail, and perspective reflections.
        gradient(g,0,560,W,208,0x14213a,0x070f1d);poly(g,0x26354b,0,607,680,535,1366,601,1366,768,0,768);poly(g,0x101b2c,0,648,685,551,1366,650,1366,768,0,768);
        for(int i=0;i<140;i++){int x=r.nextInt(W),y=590+r.nextInt(178);line(g,r.nextBoolean()?0xefa7a2:0x66becf,15+r.nextInt(55),1+r.nextInt(3),x,y,x+r.nextInt(65),y);}
        for(int i=0;i<8;i++){int x=180+i*158;line(g,0x080e19,255,5,x,560,x,692);line(g,0xeac5a8,180,2,x-15,555,x+15,555);glow(g,x,555,44,0xffc58c,105);}
        // Side buildings: layered facade, neon signs, cables.
        poly(g,0x101827,0,0,126,56,260,569,0,690);poly(g,0x24354a,0,90,110,110,224,558,0,620);poly(g,0x0b1626,1366,0,1225,82,1118,558,1366,683);poly(g,0x23344a,1366,113,1254,135,1154,548,1366,623);
        for(int i=0;i<8;i++){int y=130+i*52;line(g,0x778aa1,70,2,0,y,120+i*12,y+19);line(g,0x778aa1,70,2,1366,y,1230-i*10,y+19);}
        sign(g,95,320,"夜",0xf8a5c8);sign(g,1245,250,"光",0x79e1ea);sign(g,1158,394,"CAFE",0xf5c48b);
        line(g,0x0c1424,230,2,0,180,1366,340);line(g,0x0c1424,230,2,0,215,1366,365);glow(g,680,551,160,0xe9b2a1,45);
    }
    static void sign(Graphics2D g,int x,int y,String text,int rgb){glow(g,x+35,y+36,100,rgb,90);g.setColor(c(0x111e33));g.fillRoundRect(x,y,66,86,8,8);g.setColor(a(rgb,220));g.setStroke(new BasicStroke(2));g.drawRoundRect(x,y,66,86,8,8);g.setFont(new Font("SansSerif",Font.BOLD,text.length()>2?16:28));g.drawString(text,x+9,y+50);}
    static void sakura(Graphics2D g,Random r,boolean day){gradient(g,0,0,W,H,day?0x7ba9c5:0x17213e,day?0xffc4b3:0x916f9b);glow(g,1000,265,230,0xffe2c6,160);g.setColor(c(0xffeadb));g.fillOval(965,172,100,100);mountain(g,day?0xb29cb6:0x48516e,455,260,5);mountain(g,day?0x777b99:0x353e59,490,160,8);mountain(g,0x344e5e,515,80,4);gradient(g,0,508,W,260,0x738896,0x253b50);for(int i=0;i<140;i++){int x=r.nextInt(W),y=515+r.nextInt(250);line(g,0xf9c5ce,20+r.nextInt(55),1,x,y,x+15+r.nextInt(90),y);}poly(g,0x1e3740,0,660,240,610,490,689,800,768,0,768);poly(g,0x233d43,1366,570,1190,595,1020,710,900,768,1366,768);branch(g,r,82,760,260,285,6);branch(g,r,1350,730,1190,260,5);}
    static void branch(Graphics2D g,Random r,int x,int y,int tx,int ty,int depth){line(g,0x402d43,255,depth*3f,x,y,tx,ty);if(depth==0){for(int i=0;i<16;i++){int xx=tx+r.nextInt(70)-35,yy=ty+r.nextInt(50)-25;g.setColor(a(r.nextBoolean()?0xffb8cf:0xe785ad,80+r.nextInt(100)));g.fillOval(xx,yy,10+r.nextInt(15),8+r.nextInt(10));}return;}for(int i=0;i<2;i++){int nx=tx+(tx-x)/2+(i==0?-1:1)*(20+r.nextInt(52)),ny=ty+(ty-y)/3+20+r.nextInt(45);branch(g,r,tx,ty,nx,ny,depth-1);}}
    static void aurora(Graphics2D g,Random r,boolean day){gradient(g,0,0,W,H,day?0x345c7d:0x071225,day?0xb7c5c9:0x243d56);stars(g,r,260);for(int i=0;i<72;i++){float x=i*22-70,y=(float)(180+95*Math.sin(i*.095));glow(g,x,y,105, i%3==0?0x8d91ed:0x40d8bb,23);}g.setColor(c(0xe0e5e7));g.fillOval(1090,100,63,63);mountain(g,0x53677d,505,340,3);mountain(g,0x263d53,535,240,7);mountain(g,0x122739,575,150,9);gradient(g,0,573,W,195,0x1a3947,0x071727);for(int i=0;i<90;i++){int x=r.nextInt(W),y=580+r.nextInt(187);line(g,0x78d6c3,20+r.nextInt(50),1,x,y,x+r.nextInt(85),y);}for(int i=0;i<29;i++){int x=r.nextInt(W),y=590+r.nextInt(155),h=30+r.nextInt(90);poly(g,0x0a202b,x,y-h,x-h/3,y,x+h/3,y);}}
    public void paint(Graphics2D target,int width,int height,int index,boolean day,double seconds,int count,boolean snow){if(scene!=index||daylight!=day||background==null){background=still(index,day);scene=index;daylight=day;}Graphics2D g=(Graphics2D)target.create();double scale=Math.max(width/(double)W,height/(double)H);g.translate((width-W*scale)/2,(height-H*scale)/2);g.scale(scale,scale);g.drawImage(background,0,0,null);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);for(int i=0;i<Math.min(count,px.length);i++){float x=(float)((px[i]+seconds*(snow?12:index==0?-95:18)*speed[i])%W+W)%W,y=(float)((py[i]+seconds*(snow?24:index==0?260:25)*speed[i])%H);if(index==0&&!snow)line(g,0xc9e4ef,80,1,(int)x,(int)y,(int)x-8,(int)y+23);else{g.setColor(a(snow?0xf3f8ff:index==1?0xffb6d4:0x9af5dd,130));g.fill(new Ellipse2D.Float(x,y,snow?3:index==1?7:2,snow?3:4));}}g.dispose();}
    public static void main(String[] args)throws Exception{Path p=Path.of(args[0]);Files.createDirectories(p);for(int i=0;i<NAMES.length;i++)ImageIO.write(still(i,false),"png",p.resolve("scene-"+i+".png").toFile());}
}
