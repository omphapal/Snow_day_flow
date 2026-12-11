package dayflow;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.nio.file.*;

/** Bounded, three-depth particle simulation. Original reference image is never altered on disk. */
public final class Winter {
    static final int CAP=480;
    static final BufferedImage ART=load();
    private final float[] x=new float[CAP],y=new float[CAP],z=new float[CAP],phase=new float[CAP];
    private final BufferedImage[] flakes=new BufferedImage[3];
    private BufferedImage custom,scaled,scaledSource; private int scaledW,scaledH; private double previous=-1;
    public Winter(){Random r=new Random(701);for(int i=0;i<CAP;i++){x[i]=r.nextFloat();y[i]=r.nextFloat();z[i]=.25f+.75f*r.nextFloat();phase[i]=r.nextFloat()*6.28f;}for(int i=0;i<3;i++){int s=8+i*6;BufferedImage b=new BufferedImage(s,s,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();g.setPaint(new RadialGradientPaint(s/2f,s/2f,s/2f,new float[]{0,.25f,1},new Color[]{new Color(255,255,255,240),new Color(223,240,255,140),new Color(212,235,255,0)}));g.fillRect(0,0,s,s);g.dispose();flakes[i]=b;}}
    static BufferedImage load(){try(InputStream in=Winter.class.getResourceAsStream("/art/wolf.jpg")){if(in!=null)return ImageIO.read(in);}catch(IOException ignored){}return World.still(2,false);}
    static int bound(State s,String key,int fallback,int min,int max){try{return Math.max(min,Math.min(max,Integer.parseInt(s.get(key,Integer.toString(fallback)))));}catch(NumberFormatException e){return fallback;}}
    static boolean flag(State s,String key,boolean fallback){return Boolean.parseBoolean(s.get(key,Boolean.toString(fallback)));}
    static BufferedImage readImage(Path p)throws IOException {if(Files.size(p)>25_000_000)throw new IOException("Image exceeds 25 MB");try(ImageInputStream in=ImageIO.createImageInputStream(p.toFile())){if(in==null)throw new IOException("Unsupported image");var readers=ImageIO.getImageReaders(in);if(!readers.hasNext())throw new IOException("Unsupported image");ImageReader r=readers.next();try{r.setInput(in,true,true);int w=r.getWidth(0),h=r.getHeight(0);if(w<=0||h<=0||(long)w*h>24_000_000L)throw new IOException("Image exceeds 24 megapixels"); {var param=r.getDefaultReadParam();int step=Math.max(1,(int)Math.ceil(Math.max(w,h)/2200.0));param.setSourceSubsampling(step,step,0,0);return r.read(0,param);}}finally{r.dispose();}}}
    void custom(BufferedImage b){custom=b;}
    static void cover(Graphics2D g,BufferedImage b,int w,int h,double parX,double parY){double scale=Math.max(w/(double)b.getWidth(),h/(double)b.getHeight())*1.035;int bw=(int)Math.ceil(b.getWidth()*scale),bh=(int)Math.ceil(b.getHeight()*scale);g.drawImage(b,(w-bw)/2+(int)parX,(h-bh)/2+(int)parY,bw,bh,null);}
    void paint(Graphics2D target,int w,int h,double t,State s,boolean still,double pointerX,double pointerY,AudioDSP.Levels audio){Graphics2D g=(Graphics2D)target.create();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);double par=still?0:bound(s,"winter.parallax",35,0,100)/100.0;BufferedImage source=custom==null?ART:custom;if(scaled==null||scaledSource!=source||scaledW!=w||scaledH!=h){double ratio=Math.max(w/(double)source.getWidth(),h/(double)source.getHeight())*1.055;int bw=(int)Math.ceil(source.getWidth()*ratio),bh=(int)Math.ceil(source.getHeight()*ratio);scaled=new BufferedImage(bw,bh,BufferedImage.TYPE_INT_RGB);Graphics2D sg=scaled.createGraphics();sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);sg.drawImage(source,0,0,bw,bh,null);sg.dispose();scaledSource=source;scaledW=w;scaledH=h;}g.drawImage(scaled,(w-scaled.getWidth())/2+(int)(pointerX*par*8),(h-scaled.getHeight())/2+(int)(pointerY*par*8),null);int light=bound(s,"winter.light",24,0,60);g.setColor(new Color(198,225,255,light));g.fillRect(0,0,w,h);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
      if(flag(s,"winter.aurora",true)){for(int layer=0;layer<3;layer++){Path2D p=new Path2D.Double();for(int i=0;i<=40;i++){double q=i/40.0;double yy=h*(.09+.065*Math.sin(q*7+t*.12+layer*.55)+q*.075);if(i==0)p.moveTo(w*(.35+q*.65),yy+layer*11);else p.lineTo(w*(.35+q*.65),yy+layer*11);}g.setStroke(new BasicStroke(26-layer*7,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(new Color(layer==0?105:140,layer==2?180:226,231,12+layer*5+(int)(audio.mid()*12)));g.draw(p);}}
      int fog=bound(s,"winter.fog",20,0,80);if(fog>0){g.setPaint(new GradientPaint(0,h*.65f,new Color(215,232,246,0),0,h,new Color(215,232,246,fog)));g.fillRect(0,(int)(h*.65),w,h);}
      if(flag(s,"winter.snow",true)&&!still){double dt=previous<0?0:Math.max(0,Math.min(.15,t-previous));double pace=bound(s,"winter.speed",45,0,100)/45.0,wind=bound(s,"winter.wind",20,-100,100)/100.0;int count=bound(s,"winter.density",170,0,CAP);String q=s.get("quality","Balanced");if(q.equals("Eco"))count=Math.min(count,100);if(q.equals("Still"))count=0;double response=flag(s,"winter.reactive",true)?audio.bass():0;float size=bound(s,"winter.size",60,15,100)/60f;for(int i=0;i<count;i++){double depth=z[i];x[i]=(float)((x[i]+dt*(wind*.065+Math.sin(t*.8+phase[i])*.012)*depth*(1+response))%1+1)%1;y[i]=(float)((y[i]+dt*.08*depth*pace*(1+response*2))%1);int layer=depth>.76?2:depth>.48?1:0;int d=Math.max(2,(int)((3+depth*7)*size*(1+response*.4)));g.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,.35+depth*.55+audio.treble()*.12)));g.drawImage(flakes[layer],(int)(x[i]*w),(int)(y[i]*h),d,d,null);}g.setComposite(AlphaComposite.SrcOver);}previous=t;g.dispose();}
}
