package dayflow;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;

/** DAYFLOW 6 host: one process and one Engine shared by the wallpaper, the desktop widgets and the Studio window. */
final class App {
    final Scene scene=new Scene();final MediaBridge media=new MediaBridge();final WeatherService weather=new WeatherService();final SystemStats stats=new SystemStats();
    Engine engine;final List<Widget> widgets=new ArrayList<>();boolean editing,safe;
    private Frame wall;private volatile Win.Attachment attached;private volatile boolean covered,userPaused,battery,closed;private TrayIcon tray;private Studio studio;private Path log;
    private int attachFailures,ticks;private long retryAt;private boolean useWall,raised,sinkNeeded=true;private volatile double frameMs,fpsReal;private Rectangle lastArea;
    private final long t0=System.nanoTime();

    static void launch(String[] args){SwingUtilities.invokeLater(()->{App a=new App();try{a.start(args);}catch(Throwable e){if(e instanceof IllegalStateException&&String.valueOf(e.getMessage()).contains("already running")){try{Files.writeString(Main.profile(args,Arrays.asList(args).contains("--sqlite")).resolve("command.txt"),"open Today");}catch(IOException ignored){}System.exit(0);}a.log("startup failed: "+e);JOptionPane.showMessageDialog(null,e.getMessage()==null?e.toString():e.getMessage(),"DAYFLOW could not start",JOptionPane.ERROR_MESSAGE);System.exit(1);}});}
    private void start(String[] args)throws Exception{
        var flags=Arrays.asList(args);safe=flags.contains("--safe-mode");boolean sqlite=flags.contains("--sqlite");UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        engine=new Engine(Main.profile(args,sqlite),sqlite);log=engine.directory.resolve("dayflow.log");if(Files.exists(log)&&Files.size(log)>500_000)Files.delete(log);log("DAYFLOW 6 starting, pid "+ProcessHandle.current().pid()+(safe?" safe mode":""));Files.deleteIfExists(engine.directory.resolve("command.txt"));
        migrate();Path custom=engine.directory.resolve("winter-custom.png");if(Files.isRegularFile(custom))try{scene.custom(Winter.readImage(custom));}catch(IOException e){log("custom wallpaper unreadable");}
        scene.configure(sceneState());Files.writeString(engine.directory.resolve("dayflow.pid"),Long.toString(ProcessHandle.current().pid()));
        Runtime.getRuntime().addShutdownHook(new Thread(media::close));
        weather.configure(state(),safe);if(!safe&&Winter.flag(state(),"media.enabled",false))media.start(Winter.flag(state(),"media.audio",false));
        scene.frame(Win.metric(0),Win.metric(1),0,AudioDSP.Levels.ZERO,null); // art and glass backdrop exist before anything is shown
        useWall=!flags.contains("--no-wallpaper");if(useWall)createWall();
        Widgets.create(this,widgets);lastArea=area();applyWidgets();tray();
        Thread render=new Thread(this::renderLoop,"dayflow-render");render.setDaemon(true);render.setPriority(Thread.NORM_PRIORITY-1);render.start();
        new javax.swing.Timer(200,e->guard()).start();new javax.swing.Timer(1000,e->second()).start();
        new javax.swing.Timer(90,e->{if(!covered&&media.levels().rms()>.01)for(Widget w:widgets)if(w.live()&&w.frame.isVisible())w.pane.repaint();}).start();
        engine.onChange(()->{scene.configure(sceneState());applyWidgets();if(studio!=null)studio.refresh();});
        log("started in "+(System.nanoTime()-t0)/1_000_000+" ms");if(flags.contains("--studio"))studio("Today");
        if(state().get("ui.welcomed","").isEmpty()){notify("DAYFLOW is on your desktop","Press Win + D to see it. Right-click any widget, or the tray wolf, to customise.");change(s->s.put("ui.welcomed","1"));}
    }
    /** One-time upgrade. The previous profile is copied first; the old global privacy switch hid every widget. */
    private void migrate()throws Exception{
        if(state().get("desktop.version","").equals("6"))return;if(!state().items.isEmpty()||!state().settings.isEmpty())engine.backup(engine.directory.resolve("before-dayflow6-"+System.currentTimeMillis()+".properties"));
        boolean was=Winter.flag(state(),"privacy",false);engine.update(s->{s.put("desktop.version","6");s.put("privacy","false");s.put("widgets","true");});log("profile upgraded to desktop v6"+(was?"; legacy 'hide personal widgets' switch was on and has been reset":""));
    }
    State state(){return engine.state();}
    State sceneState(){if(!safe)return state();State s=state().copy();s.put("quality","Still");return s;}
    void log(String m){String line=LocalDateTime.now().withNano(0)+"  "+m;System.out.println(line);if(log!=null)try{Files.writeString(log,line+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}catch(IOException ignored){}}
    boolean change(Consumer<State> op){try{engine.update(op);return true;}catch(Exception e){log("change rejected: "+e);notify("Not saved",e.getMessage());return false;}}
    void notify(String t,String m){if(tray!=null)tray.displayMessage(t,m==null?"":m,TrayIcon.MessageType.NONE);}
    Rectangle area(){return GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();}
    double frameMs(){return frameMs;}
    double fps(){return fpsReal;}
    boolean attached(){return attached!=null;}

    // ---- wallpaper
    private void createWall(){
        disposeWall();try{Frame f=new Frame("DAYFLOW-WALLPAPER-"+UUID.randomUUID());f.setUndecorated(true);f.setType(Window.Type.UTILITY);f.setFocusableWindowState(false);f.setAutoRequestFocus(false);f.setIgnoreRepaint(true);f.setBackground(new Color(14,24,38));f.setBounds(-20000,-20000,2,2);f.setVisible(true);wall=f;attached=Win.attach(Win.find(null,f.getTitle()));attachFailures=0;log("wallpaper attached: "+attached);}
        catch(Exception e){attachFailures++;retryAt=System.currentTimeMillis()+Math.min(60_000,3000L*attachFailures);log("wallpaper attach failed ("+attachFailures+"): "+e.getMessage());disposeWall();if(attachFailures==3)notify("Wallpaper is waiting for the desktop",e.getMessage()+" Your normal wallpaper is unchanged.");}
    }
    private void disposeWall(){attached=null;if(wall!=null){try{wall.dispose();}catch(RuntimeException ignored){}wall=null;}}
    void restartWall(){attachFailures=0;useWall=true;createWall();}
    private void renderLoop(){
        long winStart=System.nanoTime();int frames=0;double acc=0;boolean drew=false;String lastErr="";
        while(!closed)try{
            var a=attached;Frame f=wall;Scene.P p=scene.params();int fps=p.fps(battery);boolean still=fps==0;
            if(a==null||f==null||covered||userPaused&&drew){if(a==null)drew=false;fpsReal=0;Thread.sleep(150);winStart=System.nanoTime();frames=0;acc=0;continue;}
            long s=System.nanoTime();BufferedImage img=scene.frame(a.width(),a.height(),(s-t0)/1e9,media.levels(),media.bands());
            Graphics2D g=(Graphics2D)f.getGraphics();if(g!=null){g.setTransform(new AffineTransform());g.drawImage(img,0,0,null);g.dispose();Toolkit.getDefaultToolkit().sync();drew=true;}
            double ms=(System.nanoTime()-s)/1e6;acc+=ms;frames++;if(System.nanoTime()-winStart>3_000_000_000L){frameMs=acc/frames;fpsReal=frames/((System.nanoTime()-winStart)/1e9);winStart=System.nanoTime();frames=0;acc=0;}
            Thread.sleep(Math.max(2,(still?1000:1000/fps)-(long)ms));
        }catch(InterruptedException e){return;}
        catch(Throwable e){String m=e.toString();if(!m.equals(lastErr))log("render: "+m);lastErr=m;try{Thread.sleep(500);}catch(InterruptedException x){return;}}
    }

    // ---- desktop supervision
    /** Every 200 ms: keep widgets on the desktop level, pause hidden work, recover after Explorer or display changes. */
    private void guard(){
        if(closed)return;try{
            long fg=Win.foreground(),me=ProcessHandle.current().pid(),prog=Win.progman();String cls=Win.className(fg);boolean own=fg!=0&&Win.pid(fg)==me,desk=Win.isDesktop(cls),shell=Win.isShell(cls),ownWidget=own&&widgets.stream().anyMatch(w->w.hwnd==fg);
            boolean sunk=false;if(prog!=0)for(Widget w:widgets)if(w.frame.isVisible()&&w.hwnd!=0&&Win.below(prog,w.hwnd)){sunk=true;break;}
            if(sunk&&(desk||shell||ownWidget)){for(Widget w:widgets)if(w.frame.isVisible())Win.order(w.hwnd,Win.TOPMOST);raised=true;}
            else if(fg!=0&&!shell&&!ownWidget&&(raised||sinkNeeded)){for(Widget w:widgets)if(w.frame.isVisible()){Win.order(w.hwnd,Win.NOTOPMOST);Win.order(w.hwnd,Win.BOTTOM);}raised=false;sinkNeeded=false;}
            if(ownWidget&&!raised)sinkNeeded=true;
            boolean cov=fg==0;if(!cov&&!shell&&!ownWidget&&Win.visible(fg)){int[] r=Win.rect(fg);cov=Win.maximized(fg)||r[0]<=2&&r[1]<=2&&r[2]>=Win.metric(0)-2&&r[3]>=Win.metric(1)-2;}
            if(shell&&!desk)cov=covered; // taskbar and Start keep the previous state
            if(cov!=covered){covered=cov;if(!cov)repaintAll();}
            if(useWall){var a=attached;if(a!=null){String bad=a.problem();if(!bad.isEmpty()){log("wallpaper lost: "+bad);disposeWall();retryAt=System.currentTimeMillis()+1500;}}else if(System.currentTimeMillis()>retryAt&&prog!=0)createWall();}
            Rectangle now=area();if(!now.equals(lastArea)){lastArea=now;log("work area changed to "+now);for(Widget w:widgets)if(w.frame.isVisible())w.place();}
            var info=MouseInfo.getPointerInfo();if(info!=null&&!covered)scene.lookX=Math.clamp(info.getLocation().x/(now.width/2.0)-1,-1.0,1.0);
        }catch(RuntimeException e){log("guard: "+e);}
    }
    private void second(){
        if(closed)return;ticks++;try{
            if(engine.tick(Instant.now())){boolean brk=state().get("focus.last","").equals("break");Toolkit.getDefaultToolkit().beep();notify(brk?"Break finished":"Focus session complete",brk?"Ready for the next session?":"Saved to your history. Time for a break.");}
            for(var i:state().list("Event",""))if(!i.done()&&i.date().contains("T")){LocalDateTime when=LocalDateTime.parse(i.date());int lead=Winter.bound(state(),"m."+i.id()+".lead",0,0,1440);if(!when.minusMinutes(lead).isAfter(LocalDateTime.now())){if(!Winter.flag(state(),"privacy",false))notify(i.title(),when.toLocalTime()+(lead>0?" · in "+lead+" min":" · now"));engine.update(s->s.items.put(i.id(),i.completed(true)));break;}}
        }catch(Exception e){if(ticks%60==1)log("tick: "+e);}
        if(ticks%15==1)battery=Win.power()[0]==1;if(ticks%3==0&&!covered&&widgets.stream().anyMatch(w->w.id.equals("system")&&w.frame.isVisible()))stats.sample();
        if(!covered)repaintAll();command();
        if(ticks%120==20)log(String.format("perf: %.1f fps, %.1f ms/frame, heap %d MB, covered=%s battery=%s",fpsReal,frameMs,(Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory())>>20,covered,battery));
    }
    /** File mailbox so the start/stop/diagnose scripts can talk to the running instance. */
    private void command(){Path c=engine.directory.resolve("command.txt");if(!Files.exists(c))return;try{String v=Files.readString(c).strip();Files.deleteIfExists(c);log("command: "+v);switch(v){case "stop"->exit();case "status"->status();case "edit"->edit(!editing);default->{if(v.startsWith("open "))studio(v.substring(5));}}}catch(IOException ignored){}}
    private void status()throws IOException{
        var b=new StringBuilder("DAYFLOW 6 status "+LocalDateTime.now().withNano(0)+"\n");b.append("pid ").append(ProcessHandle.current().pid()).append("\nwallpaper ").append(attached==null?"NOT ATTACHED":attached).append("\ncovered=").append(covered).append(" paused=").append(userPaused).append(" battery=").append(battery).append(" safe=").append(safe).append(String.format("%nfps=%.1f frameMs=%.1f%n",fpsReal,frameMs)).append("media: ").append(media.status()).append(" helperRunning=").append(media.connected()).append("\nweather: ").append(weather.get().status()).append("\nscreen ").append(Win.metric(0)).append("x").append(Win.metric(1)).append(" work area ").append(area()).append('\n');
        for(Widget w:widgets)b.append("widget ").append(w.id).append(" visible=").append(w.frame.isVisible()).append(" hwnd=").append(w.hwnd).append(" bounds=").append(w.frame.getBounds()).append('\n');Files.writeString(engine.directory.resolve("status.txt"),b.toString());
    }
    private void repaintAll(){for(Widget w:widgets)if(w.frame.isVisible())w.pane.repaint();}
    void applyWidgets(){boolean all=Winter.flag(state(),"widgets",true);for(Widget w:widgets){boolean want=all&&w.visible();if(want!=w.frame.isVisible()){w.show(want);sinkNeeded=true;}else if(want)w.pane.repaint();}}
    void edit(boolean on){editing=on;for(Widget w:widgets)for(Component c:w.pane.getComponents())c.setVisible(!on);repaintAll();if(on)notify("Layout editing","Drag a widget to move it, drag its corner to resize. Right-click a widget to finish.");}
    void resetLayout(){change(s->s.settings.keySet().removeIf(k->k.startsWith("w.")));for(Widget w:widgets)if(w.frame.isVisible())w.place();repaintAll();}
    /** Snaps to screen edges, centre and neighbouring widget edges within 8 px. */
    void snap(Widget self,Rectangle r){
        int bx=8,by=8,nx=r.x,ny=r.y;Rectangle a=area();List<int[]> xs=new ArrayList<>(),ys=new ArrayList<>();xs.add(new int[]{a.x,a.x+a.width-r.width,a.x+(a.width-r.width)/2});ys.add(new int[]{a.y,a.y+a.height-r.height});
        for(Widget w:widgets)if(w!=self&&w.frame.isVisible()){Rectangle o=w.frame.getBounds();xs.add(new int[]{o.x,o.x+o.width-r.width,o.x+o.width,o.x-r.width});ys.add(new int[]{o.y,o.y+o.height-r.height,o.y+o.height,o.y-r.height});}
        for(int[] l:xs)for(int v:l)if(Math.abs(v-r.x)<bx){bx=Math.abs(v-r.x);nx=v;}for(int[] l:ys)for(int v:l)if(Math.abs(v-r.y)<by){by=Math.abs(v-r.y);ny=v;}r.x=nx;r.y=ny;
    }

    // ---- shell
    void item(Menu m,String n,Runnable r){MenuItem i=new MenuItem(n);i.addActionListener(e->SwingUtilities.invokeLater(r));m.add(i);}
    private void tray(){
        if(!SystemTray.isSupported())return;PopupMenu m=new PopupMenu();item(m,"Open DAYFLOW",()->studio("Today"));item(m,"Customize wallpaper",()->studio("Wallpaper"));item(m,"Settings",()->studio("Settings"));m.addSeparator();
        item(m,"Show desktop widgets",()->change(s->s.put("widgets","true")));item(m,"Hide desktop widgets",()->change(s->s.put("widgets","false")));item(m,"Edit widget layout",()->edit(!editing));item(m,"Restore widget layout",this::resetLayout);m.addSeparator();
        CheckboxMenuItem pause=new CheckboxMenuItem("Pause animation");pause.addItemListener(e->userPaused=pause.getState());m.add(pause);Menu q=new Menu("Performance");for(String n:new String[]{"Still","Eco","Balanced","Cinematic"})item(q,n,()->change(s->s.put("quality",n)));m.add(q);
        Menu mu=new Menu("Music");item(mu,"Play / pause",()->media.command("toggle"));item(mu,"Previous",()->media.command("previous"));item(mu,"Next",()->media.command("next"));m.add(mu);m.addSeparator();
        item(m,"Restart wallpaper",this::restartWall);item(m,"Diagnostics",()->{try{status();java.awt.Desktop.getDesktop().open(engine.directory.resolve("status.txt").toFile());}catch(Exception e){log("diagnostics: "+e);}});
        item(m,"Toggle safe mode",()->{safe=!safe;scene.configure(sceneState());weather.configure(state(),safe);if(safe)media.close();else if(Winter.flag(state(),"media.enabled",false))media.start(Winter.flag(state(),"media.audio",false));notify(safe?"Safe mode on":"Safe mode off",safe?"No animation, media or network.":"");});item(m,"Exit DAYFLOW",this::exit);
        tray=new TrayIcon(icon(32),"DAYFLOW",m);tray.setImageAutoSize(true);tray.addActionListener(e->studio("Today"));try{SystemTray.getSystemTray().add(tray);}catch(AWTException e){tray=null;log("tray unavailable");}
    }
    static BufferedImage icon(int n){BufferedImage b=new BufferedImage(n,n,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();Glass.hints(g);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.setClip(new java.awt.geom.RoundRectangle2D.Float(0,0,n,n,n*.45f,n*.45f));g.drawImage(Winter.ART,0,0,n,n,760,150,1160,550,null);g.dispose();return b;}
    void studio(String page){if(studio==null)studio=new Studio(this);studio.open(page);}
    void exit(){if(closed)return;closed=true;log("exiting");for(Widget w:widgets)w.frame.dispose();disposeWall();if(tray!=null)SystemTray.getSystemTray().remove(tray);media.close();weather.close();try{Files.deleteIfExists(engine.directory.resolve("dayflow.pid"));engine.close();}catch(Exception e){e.printStackTrace();}System.exit(0);}
}
