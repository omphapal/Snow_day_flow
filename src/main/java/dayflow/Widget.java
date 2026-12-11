package dayflow;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import javax.swing.*;

/** One independent, interactive desktop window. Content is painted; hit areas are registered while painting. */
abstract class Widget {
    static final String TAG="DAYFLOW-WIDGET-"+ProcessHandle.current().pid()+"-";
    final App app;final String id,title;final JFrame frame;final Pane pane=new Pane();long hwnd;
    private record Hit(Rectangle r,Runnable run){}
    private List<Hit> hits=new ArrayList<>();protected Point hover;private BufferedImage glass;private String glassKey="";private Point press;private Rectangle pressBounds;private boolean resizing,dragged;
    protected Glass.Theme th=Glass.LIGHT;protected int W,H;protected boolean typing;
    Widget(App app,String id,String title){
        this.app=app;this.id=id;this.title=title;frame=new JFrame(TAG+id);frame.setUndecorated(true);frame.setType(Window.Type.UTILITY);frame.setBackground(new Color(0,0,0,0));frame.setFocusableWindowState(false);frame.setAutoRequestFocus(false);
        frame.setContentPane(pane);frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);frame.getAccessibleContext().setAccessibleName("DAYFLOW "+title);
    }
    /** Paints content in logical pixels inside the glass (0..W, 0..H). */
    abstract void paint(Graphics2D g);
    abstract Rectangle defaults(Rectangle area);
    boolean defaultVisible(){return true;}
    void layoutFields(){}
    void themeFields(){}
    boolean live(){return false;}
    boolean hasGlass(){return true;}
    void wheel(int n){}
    void doubleClick(){app.studio(studioPage());}
    String studioPage(){return "Today";}
    State s(){return app.state();}
    double zoom(){return Winter.bound(s(),"ui.font",100,80,150)/100.0;}
    boolean visible(){return Winter.flag(s(),"w."+id+".visible",defaultVisible());}
    void show(boolean on){if(!on){frame.setVisible(false);return;}place();if(!frame.isVisible()){frame.setVisible(true);hwnd=Win.find(null,frame.getTitle());}pane.repaint();}
    void place(){
        Rectangle a=app.area(),d=defaults(a);String k="w."+id+".";int w=Winter.bound(s(),k+"w",d.width,90,a.width),h=Winter.bound(s(),k+"h",d.height,48,a.height),x=Winter.bound(s(),k+"x",d.x,-9999,99999),y=Winter.bound(s(),k+"y",d.y,-9999,99999);
        frame.setBounds(Math.clamp(x,a.x,Math.max(a.x,a.x+a.width-w)),Math.clamp(y,a.y,Math.max(a.y,a.y+a.height-h)),w,h);glassKey="";
    }
    protected void hit(int x,int y,int w,int h,Runnable r){hits.add(new Hit(new Rectangle(x,y,w,h),r));}
    protected boolean over(int x,int y,int w,int h){return hover!=null&&new Rectangle(x,y,w,h).contains(hover);}
    protected void text(Graphics2D g,String t,Font f,Color c,float x,float y){g.setFont(f);g.setColor(c);g.drawString(t,x,y);}
    protected void right(Graphics2D g,String t,Font f,Color c,float x,float y){g.setFont(f);text(g,t,f,c,x-g.getFontMetrics().stringWidth(t),y);}
    protected void center(Graphics2D g,String t,Font f,Color c,float x,float y){g.setFont(f);text(g,t,f,c,x-(float)g.getFontMetrics().getStringBounds(t,g).getWidth()/2,y);}
    /** Round glyph button. */
    protected void glyph(Graphics2D g,String icon,int x,int y,int size,float fs,boolean primary,Runnable run){
        boolean o=over(x,y,size,size);g.setColor(primary?(o?th.accent().brighter():th.accent()):o?Glass.alpha(th.accent(),70):th.fill());g.fillRoundRect(x,y,size,size,size,size);
        g.setFont(Glass.icon(fs));var fm=g.getFontMetrics();text(g,icon,Glass.icon(fs),primary?(th.dark()?new Color(12,30,46):Color.WHITE):th.ink(),x+(size-fm.stringWidth(icon))/2f,y+(size-fm.getHeight())/2f+fm.getAscent());hit(x,y,size,size,run);
    }
    protected int pill(Graphics2D g,String t,int x,int y,boolean on,Runnable run){
        Font f=Glass.semi(11);g.setFont(f);int w=g.getFontMetrics().stringWidth(t)+18;boolean o=over(x,y,w,22);g.setColor(on?th.accent():o?Glass.alpha(th.accent(),70):th.fill());g.fillRoundRect(x,y,w,22,22,22);
        text(g,t,f,on?(th.dark()?new Color(12,30,46):Color.WHITE):th.ink(),x+9,y+15);hit(x,y,w,22,run);return w+6;
    }
    protected void header(Graphics2D g,String t){text(g,t,Glass.semi(13),th.ink(),16,25);}
    /** Widgets never take focus unless the user clicks into a text field. */
    protected void field(javax.swing.text.JTextComponent f){
        f.setOpaque(false);f.setBorder(BorderFactory.createEmptyBorder(3,9,3,9));f.setFont(Glass.font(12.5f));pane.add(f);
        f.addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){if(app.editing)return;typing=true;frame.setFocusableWindowState(true);frame.setAutoRequestFocus(true);Win.activate(hwnd);frame.toFront();f.requestFocus();SwingUtilities.invokeLater(()->{if(!frame.isFocused())Win.activate(hwnd);f.requestFocusInWindow();});}});
        f.addFocusListener(new FocusAdapter(){public void focusLost(FocusEvent e){if(!e.isTemporary()||!frame.isFocused()){typing=false;frame.setAutoRequestFocus(false);frame.setFocusableWindowState(false);}}});
    }

    final class Pane extends JPanel{
        Pane(){
            setOpaque(false);setLayout(null);
            var m=new MouseAdapter(){
                boolean corner(MouseEvent e){return e.getX()>getWidth()-30&&e.getY()>getHeight()-30;}
                @Override public void mousePressed(MouseEvent e){if(SwingUtilities.isRightMouseButton(e)){menu(e);return;}press=MouseInfo.getPointerInfo().getLocation();pressBounds=frame.getBounds();dragged=false;resizing=corner(e);}
                @Override public void mouseDragged(MouseEvent e){
                    if(!app.editing||press==null)return;Point p=MouseInfo.getPointerInfo().getLocation();int dx=p.x-press.x,dy=p.y-press.y;if(!dragged&&Math.abs(dx)+Math.abs(dy)<3)return;dragged=true;Rectangle r=new Rectangle(pressBounds),a=app.area();
                    if(resizing){r.width=Math.clamp(pressBounds.width+dx,90,Math.max(90,a.x+a.width-r.x));r.height=Math.clamp(pressBounds.height+dy,48,Math.max(48,a.y+a.height-r.y));}
                    else{r.x+=dx;r.y+=dy;app.snap(Widget.this,r);r.x=Math.clamp(r.x,a.x,Math.max(a.x,a.x+a.width-r.width));r.y=Math.clamp(r.y,a.y,Math.max(a.y,a.y+a.height-r.height));}
                    frame.setBounds(r);
                }
                @Override public void mouseReleased(MouseEvent e){if(app.editing&&dragged){Rectangle r=frame.getBounds();String k="w."+id+".";app.change(s->{s.put(k+"x",""+r.x);s.put(k+"y",""+r.y);s.put(k+"w",""+r.width);s.put(k+"h",""+r.height);});glassKey="";repaint();}press=null;}
                @Override public void mouseClicked(MouseEvent e){
                    if(!SwingUtilities.isLeftMouseButton(e)||dragged)return;if(app.editing){if(new Rectangle(getWidth()-36,4,32,32).contains(e.getPoint()))app.change(s->s.put("w."+id+".visible","false"));return;}
                    Point p=local(e.getPoint());var list=hits;for(int i=list.size()-1;i>=0;i--)if(list.get(i).r.contains(p)){list.get(i).run.run();repaint();return;}if(e.getClickCount()==2)doubleClick();
                }
                @Override public void mouseMoved(MouseEvent e){hover=local(e.getPoint());boolean h=hits.stream().anyMatch(x->x.r.contains(hover));setCursor(Cursor.getPredefinedCursor(app.editing?(corner(e)?Cursor.SE_RESIZE_CURSOR:Cursor.MOVE_CURSOR):h?Cursor.HAND_CURSOR:Cursor.DEFAULT_CURSOR));repaint();}
                @Override public void mouseExited(MouseEvent e){hover=null;repaint();}
                @Override public void mouseWheelMoved(MouseWheelEvent e){wheel(e.getWheelRotation());repaint();}
            };
            addMouseListener(m);addMouseMotionListener(m);addMouseWheelListener(m);
        }
        private Point local(Point p){double z=zoom();return new Point((int)((p.x-Glass.MARGIN)/z),(int)((p.y-Glass.MARGIN)/z));}
        private void menu(MouseEvent e){PopupMenu m=new PopupMenu();app.item(m,app.editing?"Finish editing layout":"Edit layout",()->app.edit(!app.editing));app.item(m,"Hide "+title,()->app.change(s->s.put("w."+id+".visible","false")));app.item(m,"Widget settings…",()->app.studio("Widgets"));m.addSeparator();app.item(m,"Open DAYFLOW",()->app.studio(studioPage()));add(m);m.show(this,e.getX(),e.getY());}
        @Override public void doLayout(){layoutFields();}
        @Override protected void paintComponent(Graphics b){
            Graphics2D g=(Graphics2D)b.create();Glass.hints(g);Glass.Theme t=Glass.theme(s());if(t!=th){th=t;themeFields();}double sc=g.getTransform().getScaleX();
            if(hasGlass()){Point o=frame.getLocation();int dw=(int)Math.ceil(getWidth()*sc),dh=(int)Math.ceil(getHeight()*sc),tint=Winter.bound(s(),"w."+id+".tint",Winter.bound(s(),"ui.glass",66,0,100),0,100);String key=(dragged?"drag":o.toString())+"|"+dw+"|"+dh+"|"+tint+"|"+th.dark()+"|"+app.scene.revision;if(!key.equals(glassKey)){glass=Glass.panel(app.scene,(int)(o.x*sc),(int)(o.y*sc),dw,dh,sc,tint,th.dark(),22);glassKey=key;}g.drawImage(glass,0,0,getWidth(),getHeight(),null);}
            hits=new ArrayList<>();double z=zoom();Graphics2D c=(Graphics2D)g.create();c.translate(Glass.MARGIN,Glass.MARGIN);c.clipRect(0,0,getWidth()-2*Glass.MARGIN,getHeight()-2*Glass.MARGIN);c.scale(z,z);W=(int)((getWidth()-2*Glass.MARGIN)/z);H=(int)((getHeight()-2*Glass.MARGIN)/z);Widget.this.paint(c);c.dispose();
            if(app.editing){g.setColor(new Color(20,110,160,60));g.fillRoundRect(6,6,getWidth()-12,getHeight()-12,44,44);g.setColor(new Color(255,190,110));g.setStroke(new BasicStroke(1.6f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,1,new float[]{5,5},0));g.drawRoundRect(6,6,getWidth()-12,getHeight()-12,44,44);g.setStroke(new BasicStroke(2.4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));for(int i=1;i<=3;i++)g.drawLine(getWidth()-12-i*5,getHeight()-13,getWidth()-13,getHeight()-12-i*5);
                g.setColor(new Color(170,50,50));g.fillOval(getWidth()-32,8,22,22);g.setColor(Color.WHITE);g.drawLine(getWidth()-25,15,getWidth()-17,23);g.drawLine(getWidth()-17,15,getWidth()-25,23);}
            g.dispose();
        }
        @Override protected void paintChildren(Graphics g){if(!app.editing)super.paintChildren(g);}
    }
}
