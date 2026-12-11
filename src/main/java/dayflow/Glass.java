package dayflow;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.image.*;

/** Simulated frosted glass: a widget samples DAYFLOW's own blurred wallpaper, bends it at the rim and tints it. Not a native OS material. */
final class Glass {
    record Theme(boolean dark,Color ink,Color soft,Color faint,Color accent,Color warm,Color fill){}
    static final Theme LIGHT=new Theme(false,new Color(20,40,60),new Color(58,82,104),new Color(30,62,92,52),new Color(26,116,160),new Color(196,100,30),new Color(255,255,255,120));
    static final Theme DARK=new Theme(true,new Color(242,248,255),new Color(188,206,224),new Color(200,225,255,50),new Color(120,205,245),new Color(255,178,108),new Color(255,255,255,30));
    static Theme theme(State s){return s.get("ui.theme","Light").equals("Dark")?DARK:LIGHT;}
    private static final java.util.Set<String> FAMILIES=java.util.Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
    static String pick(String... names){for(String n:names)if(FAMILIES.contains(n))return n;return "SansSerif";}
    static final String UI=pick("Segoe UI"),SEMI=pick("Segoe UI Semibold","Segoe UI"),LIGHTF=pick("Segoe UI Light","Segoe UI"),ICONS=pick("Segoe Fluent Icons","Segoe MDL2 Assets");
    static Font font(float size){return new Font(UI,Font.PLAIN,1).deriveFont(size);}
    static Font semi(float size){return new Font(SEMI,Font.PLAIN,1).deriveFont(size);}
    static Font thin(float size){return new Font(LIGHTF,Font.PLAIN,1).deriveFont(size);}
    static Font icon(float size){return new Font(ICONS,Font.PLAIN,1).deriveFont(size);}
    static Color alpha(Color c,int a){return new Color(c.getRed(),c.getGreen(),c.getBlue(),Math.clamp(a,0,255));}
    static final int MARGIN=8;
    /** Bakes one glass panel. Positions in device pixels, tint 0..100. */
    static BufferedImage panel(Scene scene,int sx,int sy,int w,int h,double scale,int tint,boolean dark,double radius){
        BufferedImage img=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);int[] px=((DataBufferInt)img.getRaster().getDataBuffer()).getData();
        double m=MARGIN*scale,r=Math.min(radius*scale,Math.min(w,h)/2.0-m),cx=w/2.0,cy=h/2.0,hx=cx-m-r,hy=cy-m-r,base=.30+.62*tint/100.0;
        for(int j=0;j<h;j++)for(int i=0;i<w;i++){
            double dx=i+.5-cx,dy=j+.5-cy,qx=Math.abs(dx)-hx,qy=Math.abs(dy)-hy,ax=Math.max(qx,0),ay=Math.max(qy,0),len=Math.hypot(ax,ay),d=len+Math.min(Math.max(qx,qy),0)-r;
            if(d>.5){double t=Math.max(0,1-Math.max(0,d-1-Math.max(0,dy/cy)*2*scale)/(m*.95));px[j*w+i]=(int)(t*t*62)<<24|0x061626;continue;}
            double nx=0,ny=0;if(len>0){nx=ax/len*Math.signum(dx);ny=ay/len*Math.signum(dy);}else if(qx>qy)nx=Math.signum(dx);else ny=Math.signum(dy);
            double rim=Math.clamp(1+d/(13*scale),0.0,1.0);rim*=rim;int c=scene.backdrop(sx+i+nx*rim*30*scale,sy+j+ny*rim*30*scale);
            double v=j/(double)h,tr=dark?12:246-v*14,tg=dark?24:250-v*8,tb=dark?42:255-v*2,k=Math.min(.97,base*(dark?.85:1)+(dark?0:.07*(1-v)));
            double R=(c>>16&255)*(1-k)+tr*k,G=(c>>8&255)*(1-k)+tg*k,B=(c&255)*(1-k)+tb*k;
            double edge=Math.clamp(1-Math.abs(d+1.1*scale)/(1.1*scale),0.0,1.0),lit=.35+.65*Math.max(0,-(nx*.5+ny*.86)),sp=edge*lit*(dark?.55:.95)+rim*.10*lit;
            R+=(255-R)*sp;G+=(255-G)*sp;B+=(255-B)*sp;
            px[j*w+i]=(int)(Math.clamp(.5-d,0.0,1.0)*(tint>92?255:244))<<24|(int)R<<16|(int)G<<8|(int)B;
        }
        return img;
    }
    static String fit(Graphics2D g,String s,int max){var fm=g.getFontMetrics();if(fm.stringWidth(s)<=max)return s;while(s.length()>1&&fm.stringWidth(s+"…")>max)s=s.substring(0,s.offsetByCodePoints(s.length(),-1));return s+"…";}
    static void ring(Graphics2D g,double x,double y,double d,double stroke,double part,Color track,Color c){g.setStroke(new BasicStroke((float)stroke,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(track);g.draw(new Arc2D.Double(x,y,d,d,0,360,0));if(part>0){g.setColor(c);g.draw(new Arc2D.Double(x,y,d,d,90,-360*Math.min(1,part),0));}}
    static void hints(Graphics2D g){g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);}
}
