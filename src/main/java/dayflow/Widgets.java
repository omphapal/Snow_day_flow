package dayflow;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import javax.swing.*;

/** The desktop widget set. Every value shown comes from the shared profile, Windows, or an explicitly enabled service. */
final class Widgets {
    static final int COL=258;
    static void create(App a,List<Widget> out){out.addAll(List.of(new Clock(a),new Weather(a),new Calendar(a),new Music(a),new Tasks(a),new Notes(a),new Focus(a),new Progress(a),new Machine(a),new Dock(a)));}
    static Rectangle column(Rectangle a,int col,int y,int h){return new Rectangle(a.x+a.width-(COL+2)*(col+1)-6,a.y+y,COL,h);}
    static String hm(long s){return s>=3600?String.format("%d:%02d:%02d",s/3600,s/60%60,s%60):String.format("%02d:%02d",s/60,s%60);}
    static boolean hidden(Widget w){return Winter.flag(w.s(),"privacy",false);}

    static final class Clock extends Widget{
        Clock(App a){super(a,"clock","Clock");}
        Rectangle defaults(Rectangle a){return column(a,0,4,126);}
        String studioPage(){return "Widgets";}
        void paint(Graphics2D g){
            ZoneId z;try{z=s().get("clock.zone","").isBlank()?ZoneId.systemDefault():ZoneId.of(s().get("clock.zone",""));}catch(DateTimeException e){z=ZoneId.systemDefault();}
            ZonedDateTime n=ZonedDateTime.now(z);boolean sec=Winter.flag(s(),"clock.seconds",false),h12=Winter.flag(s(),"clock.12h",false);String style=s().get("clock.style","Airy"),date=n.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),time=n.format(DateTimeFormatter.ofPattern((h12?"h:mm":"HH:mm")+(sec?":ss":"")));
            if(style.equals("Analog")){double d=Math.min(H-20,W*.45),cx=14+d/2,cy=H/2.0;Glass.ring(g,cx-d/2,cy-d/2,d,2,1,th.faint(),th.faint());g.setColor(th.soft());for(int i=0;i<12;i++){double an=i*Math.PI/6,r=d/2-6;g.fill(new Ellipse2D.Double(cx+Math.sin(an)*r-1.2,cy-Math.cos(an)*r-1.2,2.4,2.4));}
                hand(g,cx,cy,(n.getHour()%12+n.getMinute()/60.0)/12,d*.26,4,th.ink());hand(g,cx,cy,n.getMinute()/60.0,d*.38,2.6f,th.ink());if(sec)hand(g,cx,cy,n.getSecond()/60.0,d*.40,1.2f,th.warm());
                int x=(int)(d+30);text(g,n.format(DateTimeFormatter.ofPattern("EEEE")),Glass.semi(17),th.ink(),x,H/2f-4);text(g,n.format(DateTimeFormatter.ofPattern("d MMMM yyyy")),Glass.font(12),th.soft(),x,H/2f+14);return;}
            Font f=style.equals("Bold")?Glass.semi(56):Glass.thin(62);g.setFont(f);float scale=Math.min(1f,(W-34f)/g.getFontMetrics().stringWidth(time))*Math.min(1.9f,Math.max(.6f,H/110f));scale=Math.min(scale,(W-34f)/g.getFontMetrics().stringWidth(time));f=f.deriveFont(f.getSize2D()*scale);
            float base=H*.60f;text(g,time,f,th.ink(),15,base);if(h12){g.setFont(f);text(g,n.format(DateTimeFormatter.ofPattern("a")),Glass.semi(13),th.warm(),20+g.getFontMetrics(f).stringWidth(time),base);}
            text(g,date,Glass.semi(13.5f),th.soft(),18,base+25);
        }
        private static void hand(Graphics2D g,double x,double y,double turn,double len,float w,Color c){g.setColor(c);g.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));double a=turn*2*Math.PI;g.draw(new Line2D.Double(x,y,x+Math.sin(a)*len,y-Math.cos(a)*len));}
    }

    static final class Weather extends Widget{
        Weather(App a){super(a,"weather","Weather");}
        Rectangle defaults(Rectangle a){return column(a,0,130,132);}
        String studioPage(){return "Connections";}
        void paint(Graphics2D g){
            var r=app.weather.get();String city=s().get("winter.city","");if(city.equals("Location off"))city="";g.setFont(Glass.semi(13));
            if(r.temperature().isBlank()){boolean on=Winter.flag(s(),"weather.enabled",false);header(g,city.isBlank()?"Weather":Glass.fit(g,city,W-30));text(g,on?r.status():"Location is off. Choose a city",Glass.font(12.5f),th.soft(),16,48);text(g,on?"":"to see live weather here.",Glass.font(12.5f),th.soft(),16,65);pill(g,on?"Change city":"Choose a city",16,H-36,!on,()->app.studio("Connections"));return;}
            text(g,Glass.fit(g,city,W-110),Glass.semi(13),th.ink(),16,25);right(g,r.status().startsWith("Offline")?"offline · "+r.updated():"updated "+r.updated(),Glass.font(10),th.soft(),W-16,24);
            text(g,r.temperature().replaceAll("\\.\\d+",""),Glass.thin(36),th.ink(),15,64);sky(g,r.code(),W-52,34,32);text(g,r.description(),Glass.semi(12.5f),th.ink(),104,50);text(g,r.humidity()+" humid · "+r.wind(),Glass.font(10.5f),th.soft(),104,66);
            g.setColor(th.faint());g.fillRect(16,75,W-32,1);if(H<104)return;text(g,r.sun(),Glass.font(10.5f),th.soft(),16,H>=112?92:90);float x=16;int n=Math.min(3,r.days().size()-1),cw=n>0?(W-32)/n:0;for(int i=1;i<=n;i++){var d=r.days().get(i);text(g,d.name(),Glass.semi(10.5f),th.ink(),x,108);text(g,d.high()+"° / "+d.low()+"°",Glass.font(10.5f),th.soft(),x+28,108);x+=cw;}
        }
        private void sky(Graphics2D g,int code,int x,int y,int d){
            boolean cloud=code>=2,wet=code>=51&&code<=67||code>=80,snow=code>=71&&code<=77||code==85||code==86;if(code<=2){g.setColor(th.warm());g.fillOval(x+6,y,d-10,d-10);}
            if(cloud){g.setColor(th.soft());g.fillOval(x,y+11,16,15);g.fillOval(x+8,y+5,19,20);g.fillRoundRect(x+4,y+15,27,11,11,11);}g.setColor(th.accent());if(wet||snow)for(int i=0;i<3;i++)if(snow)g.fillOval(x+6+i*8,y+29,3,3);else g.drawLine(x+9+i*8,y+28,x+6+i*8,y+33);
        }
    }

    static final class Calendar extends Widget{
        private YearMonth month=YearMonth.now();private LocalDate sel=LocalDate.now();private LocalDate today=LocalDate.now();
        Calendar(App a){super(a,"calendar","Calendar");}
        Rectangle defaults(Rectangle a){return column(a,0,262,Math.clamp(a.height-262-8,200,330));}
        String studioPage(){return "Calendar";}
        void wheel(int n){month=month.plusMonths(n);}
        void paint(Graphics2D g){
            LocalDate t=LocalDate.now();if(!t.equals(today)){today=t;sel=t;month=YearMonth.from(t);}
            header(g,month.format(DateTimeFormatter.ofPattern("MMMM yyyy")));glyph(g,"\uE76B",W-92,8,24,9,false,()->month=month.minusMonths(1));glyph(g,"\uE76C",W-64,8,24,9,false,()->month=month.plusMonths(1));glyph(g,"\uE710",W-36,8,24,10,true,()->{if(Forms.item(app,"Event",null,sel))pane.repaint();});
            DayOfWeek first=WeekFields.of(Locale.getDefault()).getFirstDayOfWeek();int cw=(W-24)/7,rows=(Math.floorMod(month.atDay(1).getDayOfWeek().getValue()-first.getValue(),7)+month.lengthOfMonth()+6)/7,gridTop=52,rh=Math.clamp((H-gridTop-62)/rows,19,30);for(int i=0;i<7;i++)center(g,first.plus(i).getDisplayName(TextStyle.SHORT,Locale.getDefault()).substring(0,2),Glass.semi(10),th.soft(),12+cw*i+cw/2f,45);
            var marks=new HashSet<String>();if(!hidden(this))for(var i:s().items.values())if(i.kind().equals("Event")||i.kind().equals("Task")&&!i.done())marks.add(i.date().length()>=10?i.date().substring(0,10):"");
            LocalDate d=month.atDay(1);d=d.minusDays(Math.floorMod(d.getDayOfWeek().getValue()-first.getValue(),7));
            for(int k=0;k<rows*7;k++){int x=12+(k%7)*cw,y=gridTop+(k/7)*rh,cx=x+cw/2,sz=Math.min(rh,24)-1;LocalDate day=d.plusDays(k);boolean in=YearMonth.from(day).equals(month);
                if(day.equals(t)){g.setColor(th.accent());g.fillOval(cx-sz/2,y+(rh-sz)/2,sz,sz);}else if(day.equals(sel)){g.setColor(th.faint());g.fillOval(cx-sz/2,y+(rh-sz)/2,sz,sz);}
                center(g,""+day.getDayOfMonth(),day.equals(t)?Glass.semi(11.5f):Glass.font(11.5f),day.equals(t)?(th.dark()?new Color(12,30,46):Color.WHITE):in?th.ink():Glass.alpha(th.soft(),110),cx,y+rh/2f+4);if(marks.contains(day.toString())){g.setColor(th.warm());g.fillOval(cx-2,y+rh-5,4,4);}hit(x,y,cw,rh,()->{sel=day;month=YearMonth.from(day);});}
            int y=gridTop+rows*rh+8;g.setColor(th.faint());g.fillRect(16,y-4,W-32,1);y+=14;if(hidden(this)){text(g,"Private",Glass.font(11.5f),th.soft(),16,y);return;}
            var list=s().items.values().stream().filter(i->(i.kind().equals("Event")||i.kind().equals("Task")&&!i.done())&&i.date().startsWith(sel.toString())).sorted(Comparator.comparing(State.Item::date)).toList();
            if(list.isEmpty()){var up=s().list("Event","").stream().filter(i->i.date().compareTo(LocalDateTime.now().toString())>0).findFirst();g.setFont(Glass.font(11.5f));text(g,Glass.fit(g,up.map(i->"Next: "+i.title()+" · "+LocalDate.parse(i.date().substring(0,10)).format(DateTimeFormatter.ofPattern("d MMM"))).orElse(sel.equals(t)?"Nothing planned today":"Nothing planned"),W-32),Glass.font(11.5f),th.soft(),16,y);return;}
            for(var i:list){if(y>H-6)break;String time=i.date().contains("T")?i.date().substring(11,16):"Task";text(g,time,Glass.semi(11),th.accent(),16,y);g.setFont(Glass.font(11.5f));text(g,Glass.fit(g,i.title(),W-74),Glass.font(11.5f),th.ink(),56,y);hit(12,y-13,W-24,17,()->Forms.item(app,i.kind(),i,sel));y+=18;}
        }
    }

    static final class Music extends Widget{
        Music(App a){super(a,"music","Music");}
        Rectangle defaults(Rectangle a){return column(a,1,4,150);}
        boolean live(){return true;}
        String studioPage(){return "Connections";}
        void paint(Graphics2D g){
            var t=app.media.track();boolean on=Winter.flag(s(),"media.enabled",false);
            if(t.title().isBlank()){header(g,"Music");g.setFont(Glass.font(12.5f));text(g,on?(app.safe?"Off in safe mode.":"Nothing is playing. Start a song in any app."):"See and control what is playing",Glass.font(12.5f),th.soft(),16,50);if(!on)text(g,"in Spotify, your browser and more.",Glass.font(12.5f),th.soft(),16,67);else if(!app.media.connected()&&!app.safe)text(g,app.media.status(),Glass.font(11),th.warm(),16,68);
                if(!on)pill(g,"Connect music",16,H-36,true,()->Forms.enableMedia(app));else pill(g,"Music settings",16,H-36,false,()->app.studio("Connections"));return;}
            int art=62;Shape old=g.getClip();g.clip(new RoundRectangle2D.Float(14,14,art,art,16,16));var img=app.media.art();if(img!=null){g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);double k=Math.max(art/(double)img.getWidth(),art/(double)img.getHeight());int w=(int)Math.ceil(img.getWidth()*k),h=(int)Math.ceil(img.getHeight()*k);g.drawImage(img,14+(art-w)/2,14+(art-h)/2,w,h,null);}else{g.setColor(th.faint());g.fillRect(14,14,art,art);g.setClip(old);center(g,"\uE8D6",Glass.icon(22),th.soft(),14+art/2f,53);}g.setClip(old);
            int x=88;g.setFont(Glass.semi(14));text(g,Glass.fit(g,t.title(),W-x-14),Glass.semi(14),th.ink(),x,30);g.setFont(Glass.font(12));text(g,Glass.fit(g,t.artist(),W-x-14),Glass.font(12),th.soft(),x,47);g.setFont(Glass.font(10.5f));String src=app(t.app());text(g,Glass.fit(g,(t.album().isBlank()?"":t.album()+" · ")+src,W-x-14),Glass.font(10.5f),th.soft(),x,63);
            int y=86;if(t.duration()>0){g.setColor(th.faint());g.fillRoundRect(16,y,W-32,4,4,4);g.setColor(th.accent());g.fillRoundRect(16,y,(int)((W-32)*Math.min(1,t.position()/(double)t.duration())),4,4,4);if(H>=130){text(g,hm(t.position()/1000),Glass.font(10),th.soft(),16,y+17);right(g,hm(t.duration()/1000),Glass.font(10),th.soft(),W-16,y+17);}}
            int cy=H-40;glyph(g,"\uE892",W/2-52,cy+2,28,11,false,()->app.media.command("previous"));glyph(g,t.playing()?"\uE769":"\uE768",W/2-17,cy-2,34,13,true,()->app.media.command("toggle"));glyph(g,"\uE893",W/2+24,cy+2,28,11,false,()->app.media.command("next"));
            float[] b=app.media.bands();for(int i=0;i<10;i++){int h=(int)Math.max(2,Math.min(1,b[i*3])*24);g.setColor(Glass.alpha(th.accent(),app.media.levels().rms()>.004?190:50));g.fillRoundRect(18+i*5,cy+30-h,3,h,3,3);}
            if(app.media.sessions().size()>1)glyph(g,"\uE8AB",W-42,cy+3,26,11,false,()->app.media.command("session"));
        }
        private static String app(String id){String v=id.toLowerCase(Locale.ROOT);for(String[] m:new String[][]{{"spotify","Spotify"},{"chrome","Chrome"},{"msedge","Edge"},{"brave","Brave"},{"firefox","Firefox"},{"zune","Media Player"},{"vlc","VLC"}})if(v.contains(m[0]))return m[1];String n=id.replaceAll("(?i)\\.exe$","");return n.substring(n.lastIndexOf('\\')+1);}
    }

    static final class Tasks extends Widget{
        private final JTextField add=new JTextField();private int scroll,tab;
        Tasks(App a){super(a,"tasks","Tasks");field(add);add.addActionListener(e->{String t=add.getText().strip();if(!t.isEmpty()&&app.change(s->s.add("Task",t,"",LocalDate.now().toString())))add.setText("");});add.getAccessibleContext().setAccessibleName("Add a task");}
        Rectangle defaults(Rectangle a){return column(a,1,154,Math.clamp(a.height-154-158,190,330));}
        void layoutFields(){double z=zoom();add.setBounds((int)(22*z),(int)(pane.getHeight()-46*z),(int)(pane.getWidth()-44*z),(int)(26*z));}
        void themeFields(){add.setForeground(th.ink());add.setCaretColor(th.ink());}
        void wheel(int n){scroll=Math.max(0,scroll+n);}
        void paint(Graphics2D g){
            LocalDate t=LocalDate.now();int total=s().totalToday(t),done=s().doneToday(t);header(g,"Tasks");Glass.ring(g,W-46,10,30,4,total==0?0:done/(double)total,th.faint(),th.accent());center(g,total==0?"–":Math.round(100.0*done/total)+"",Glass.semi(10),th.ink(),W-31,29);text(g,total==0?"No tasks today":done+" of "+total+" done today",Glass.font(11),th.soft(),16,41);
            int px=16;String[] names={"Today","Upcoming","All"};for(int i=0;i<3;i++){final int k=i;px+=pill(g,names[i],px,50,tab==i,()->{tab=k;scroll=0;});}
            if(hidden(this)){text(g,"Private",Glass.font(12.5f),th.soft(),16,96);}else{
                var list=s().list("Task","").stream().filter(i->tab==2||(tab==1?!i.done()&&i.date().compareTo(t.toString())>0:i.date().equals(t.toString())||!i.done()&&i.date().compareTo(t.toString())<0)).sorted(Comparator.comparing(State.Item::done).thenComparing(i->prio(s(),i.id()),Comparator.reverseOrder()).thenComparing(State.Item::date)).toList();
                int y=82,rh=25,fit=Math.max(1,(H-40-y)/rh);scroll=Math.min(scroll,Math.max(0,list.size()-fit));if(list.isEmpty())text(g,tab==1?"Nothing coming up":"All clear. Add something below.",Glass.font(12.5f),th.soft(),16,y+18);
                for(int n=scroll;n<list.size()&&n<scroll+fit;n++){var i=list.get(n);boolean late=!i.done()&&i.date().compareTo(t.toString())<0,ov=over(8,y,W-16,rh);if(ov){g.setColor(th.fill());g.fillRoundRect(8,y,W-16,rh,12,12);}
                    g.setStroke(new BasicStroke(1.6f));g.setColor(prio(s(),i.id())==2?th.warm():th.accent());if(i.done()){g.fillOval(16,y+5,15,15);g.setColor(th.dark()?new Color(12,30,46):Color.WHITE);g.drawPolyline(new int[]{20,23,28},new int[]{y+13,y+16,y+10},3);}else g.drawOval(16,y+5,15,15);
                    g.setFont(Glass.font(12.5f));String tag=late?"overdue":i.date().equals(t.toString())?s().meta(i.id(),"cat"):LocalDate.parse(i.date()).format(DateTimeFormatter.ofPattern("d MMM"));int tw=tag.isEmpty()?0:g.getFontMetrics(Glass.font(10)).stringWidth(tag)+8;String title=Glass.fit(g,i.title(),W-56-tw-(ov?20:0));text(g,title,Glass.font(12.5f),i.done()?Glass.alpha(th.soft(),170):th.ink(),39,y+17);if(i.done()){g.setStroke(new BasicStroke(1));g.drawLine(39,y+13,39+g.getFontMetrics().stringWidth(title),y+13);}
                    if(!tag.isEmpty())right(g,tag,Glass.font(10),late?th.warm():th.soft(),W-16-(ov?20:0),y+16);hit(38,y,W-50,rh,()->Forms.item(app,"Task",i,t));hit(8,y,30,rh,()->app.change(s->s.complete(i.id(),!i.done(),LocalDate.now())));if(ov){text(g,"\uE74D",Glass.icon(11),th.soft(),W-28,y+17);hit(W-32,y,24,rh,()->app.change(s->s.remove(i.id())));}y+=rh;}
            }
            g.setColor(th.fill());g.fillRoundRect(12,H-38,W-24,28,28,28);if(add.getText().isEmpty()&&!add.isFocusOwner())text(g,"+  Add a task for today",Glass.font(12),th.soft(),22,H-20);
        }
        static int prio(State s,String id){return switch(s.meta(id,"prio")){case "High"->2;case "Low"->0;default->1;};}
    }

    static final class Notes extends Widget{
        private final JTextArea body=new JTextArea();private String current="";private boolean loading;private final javax.swing.Timer save=new javax.swing.Timer(900,e->flush());
        static final Map<String,Color> COLORS=new LinkedHashMap<>();static{COLORS.put("Ice",new Color(150,205,240));COLORS.put("Amber",new Color(250,190,110));COLORS.put("Mint",new Color(140,215,180));COLORS.put("Rose",new Color(240,160,170));}
        Notes(App a){super(a,"notes","Notes");save.setRepeats(false);body.setLineWrap(true);body.setWrapStyleWord(true);field(body);body.getAccessibleContext().setAccessibleName("Quick note");body.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){void c(){if(!loading)save.restart();}public void insertUpdate(javax.swing.event.DocumentEvent e){c();}public void removeUpdate(javax.swing.event.DocumentEvent e){c();}public void changedUpdate(javax.swing.event.DocumentEvent e){}});}
        Rectangle defaults(Rectangle a){int top=154+Math.clamp(a.height-154-158,190,330);return column(a,1,top,Math.max(120,a.height-top-8));}
        String studioPage(){return "Notes";}
        void layoutFields(){double z=zoom();body.setBounds((int)(20*z),(int)(40*z),(int)(pane.getWidth()-40*z),(int)(pane.getHeight()-56*z));}
        void themeFields(){body.setForeground(th.ink());body.setCaretColor(th.ink());}
        private List<State.Item> list(){return s().list("Note","").stream().sorted(Comparator.comparing((State.Item i)->s().meta(i.id(),"pin")).reversed().thenComparing(Comparator.comparing(State.Item::date).reversed())).toList();}
        void flush(){String text=body.getText();String first=text.strip().lines().findFirst().orElse("");var old=s().items.get(current);if(old==null){if(first.isEmpty())return;app.change(s->current=s.add("Note",clip(first),text,LocalDate.now().toString()).id());}else if(!old.body().equals(text)){boolean auto=old.title().equals(clip(old.body().strip().lines().findFirst().orElse("")));app.change(s->s.items.put(old.id(),old.edited(auto&&!first.isEmpty()?clip(first):old.title(),text,old.date())));}}
        private static String clip(String v){return v.length()>60?v.substring(0,60):v;}
        private void load(String id){if(save.isRunning()){save.stop();flush();}current=id;var i=s().items.get(id);loading=true;body.setText(i==null?"":i.body());loading=false;}
        void paint(Graphics2D g){
            var l=list();if(!hidden(this)){if(!current.isEmpty()&&!s().items.containsKey(current))load(l.isEmpty()?"":l.getFirst().id());if(current.isEmpty()&&body.getText().isEmpty()&&!l.isEmpty()&&!body.isFocusOwner())load(l.getFirst().id());var i=s().items.get(current);if(i!=null&&!body.isFocusOwner()&&!save.isRunning()&&!body.getText().equals(i.body()))load(current);}body.setVisible(!hidden(this)&&!app.editing);
            var it=s().items.get(current);Color tone=COLORS.getOrDefault(it==null?"Ice":s().meta(current,"color"),COLORS.get("Ice"));g.setColor(Glass.alpha(tone,th.dark()?46:80));g.fillRoundRect(0,0,W,H,44,44);header(g,hidden(this)?"Notes · private":it==null?"New note":"Notes");
            int x=W-36;glyph(g,"\uE710",x,8,24,10,true,()->{load("");body.setText("");});x-=28;int idx=-1;for(int k=0;k<l.size();k++)if(l.get(k).id().equals(current))idx=k;final int at=idx;if(l.size()>1||it==null&&!l.isEmpty()){glyph(g,"\uE76C",x,8,24,9,false,()->load(l.get((at+1)%l.size()).id()));x-=28;}if(it!=null){boolean pin=s().meta(current,"pin").equals("1");glyph(g,pin?"\uE77A":"\uE718",x,8,24,10,false,()->app.change(s->s.meta(current,"pin",pin?"":"1")));x-=28;glyph(g,"\uE790",x,8,24,10,false,()->{var k=new ArrayList<>(COLORS.keySet());String c=s().meta(current,"color");app.change(s->s.meta(current,"color",k.get((k.indexOf(c.isEmpty()?"Ice":c)+1)%k.size())));});}
            if(body.getText().isEmpty()&&!body.isFocusOwner()&&!hidden(this))text(g,"Write something…  it saves itself.",Glass.font(12.5f),th.soft(),21,54);
        }
    }

    static final class Focus extends Widget{
        Focus(App a){super(a,"focus","Focus");}
        Rectangle defaults(Rectangle a){return new Rectangle(Math.max(a.x,a.x+a.width-2*(COL+2)-6-266),a.y+a.height-238,262,150);}
        String studioPage(){return "Focus";}
        void paint(Graphics2D g){
            State s=s();Instant now=Instant.now();boolean run=s.focusing(),paused=s.paused(),brk=run&&s.onBreak();long left=s.remaining(now),full=Math.max(1,s.number("focus.minutes")*60);int mins=Winter.bound(s,"focus.length",25,1,180);
            int d=Math.min(H-24,104);Glass.ring(g,14,(H-d)/2.0,d,7,run?1-left/(double)full:0,th.faint(),brk?th.warm():th.accent());center(g,hm(run?left:mins*60L),Glass.thin(run&&left>=3600?22:28),th.ink(),14+d/2f,H/2f+8);center(g,run?(paused?"paused":brk?"break":"focus"):"ready",Glass.font(10),th.soft(),14+d/2f,H/2f+23);
            int x=d+30;text(g,brk?"Take a breath":"Focus",Glass.semi(13),th.ink(),x,25);text(g,s.focusMinutes(LocalDate.now())+" min today",Glass.font(11),th.soft(),x,41);
            if(run){glyph(g,paused?"\uE768":"\uE769",x,52,34,13,true,()->app.change(q->{if(q.paused())q.resumeFocus(Instant.now());else q.pauseFocus(Instant.now());}));glyph(g,"\uE71A",x+42,55,28,11,false,()->app.change(State::cancelFocus));}
            else{glyph(g,"\uE768",x,52,34,13,true,()->app.change(q->q.startFocus(mins,Instant.now())));pill(g,"Break 5",x+42,58,false,()->app.change(q->q.startBreak(5,Instant.now())));int px=x;for(int m:new int[]{15,25,50})px+=pill(g,""+m,px,H-34,mins==m,()->app.change(q->q.put("focus.length",""+m)));}
            if(run){text(g,paused?"Session paused":"Until "+LocalTime.now().plusSeconds(left).format(DateTimeFormatter.ofPattern("HH:mm")),Glass.font(11),th.soft(),x,H-18);}
        }
        void wheel(int n){if(!s().focusing())app.change(q->q.put("focus.length",""+Math.clamp(Winter.bound(q,"focus.length",25,1,180)-n*5,5,180)));}
    }

    static final class Progress extends Widget{
        Progress(App a){super(a,"progress","Progress");}
        Rectangle defaults(Rectangle a){return column(a,2,a.height-250,164);}
        boolean defaultVisible(){return false;}
        String studioPage(){return "Insights";}
        void paint(Graphics2D g){
            LocalDate t=LocalDate.now();header(g,"This week");int st=s().streak(t,s()::activeOn);right(g,st==0?"":st+"-day streak",Glass.semi(11),th.warm(),W-16,25);int max=0,sum=0;int[] f=new int[7];for(int i=0;i<7;i++){f[i]=s().focusMinutes(t.minusDays(6-i));max=Math.max(max,f[i]);sum+=f[i];}
            if(sum==0&&s().items.values().stream().noneMatch(i->i.kind().equals("Task")&&i.done())){text(g,"Finish a task or a focus session",Glass.font(12.5f),th.soft(),16,56);text(g,"and your week will appear here.",Glass.font(12.5f),th.soft(),16,73);return;}
            int cw=(W-32)/7,top=40,bh=H-top-44;for(int i=0;i<7;i++){LocalDate d=t.minusDays(6-i);int x=16+i*cw,h=max==0?0:bh*f[i]/max;g.setColor(th.faint());g.fillRoundRect(x+4,top,cw-8,bh,8,8);g.setColor(d.equals(t)?th.accent():Glass.alpha(th.accent(),140));if(h>0)g.fillRoundRect(x+4,top+bh-h,cw-8,h,8,8);center(g,d.getDayOfWeek().getDisplayName(TextStyle.NARROW,Locale.getDefault()),Glass.font(10),th.soft(),x+cw/2f,top+bh+13);}
            text(g,sum+" focus min · "+s().completedOn(t)+" tasks finished today",Glass.font(11),th.soft(),16,H-14);
        }
    }

    static final class Machine extends Widget{
        Machine(App a){super(a,"system","System monitor");}
        Rectangle defaults(Rectangle a){return column(a,2,4,132);}
        boolean defaultVisible(){return false;}
        String studioPage(){return "Settings";}
        void paint(Graphics2D g){var m=app.stats;header(g,"System");if(!m.ready){text(g,"Reading sensors…",Glass.font(12),th.soft(),16,48);return;}String[] n={"CPU","Memory","Disk"};double[] v={m.cpu,m.ram,m.disk};int y=42;for(int i=0;i<3;i++){text(g,n[i],Glass.font(11.5f),th.soft(),16,y);right(g,Math.round(v[i]*100)+"%",Glass.semi(11.5f),th.ink(),W-16,y);g.setColor(th.faint());g.fillRoundRect(74,y-7,W-132,5,5,5);g.setColor(v[i]>.9?th.warm():th.accent());g.fillRoundRect(74,y-7,(int)((W-132)*v[i]),5,5,5);y+=20;}text(g,(m.battery<0?"":(m.onBattery?"Battery ":"Charging ")+m.battery+"%   ")+"↓ "+SystemStats.rate(m.down)+"  ↑ "+SystemStats.rate(m.up),Glass.font(11),th.soft(),16,H-13);}
    }

    static final class Dock extends Widget{
        record Entry(String name,String icon,String page){}
        static final List<Entry> ALL=List.of(new Entry("Live","\uE91B","Wallpaper"),new Entry("Today","\uE80F","Today"),new Entry("Tasks","\uE9D5","Tasks"),new Entry("Calendar","\uE787","Calendar"),new Entry("Focus","\uE916","Focus"),new Entry("Create","\uE70F","Create"),new Entry("Notes","\uE70B","Notes"),new Entry("Library","\uE8F1","Library"),new Entry("Learning","\uE7BE","Learning"),new Entry("Music","\uE8D6","Connections"),new Entry("Insights","\uE9D2","Insights"),new Entry("Settings","\uE713","Settings"));
        private long lastHover=System.currentTimeMillis();
        Dock(App a){super(a,"dock","Dock");}
        Rectangle defaults(Rectangle a){int w=Math.min(a.width,ALL.size()*46+40);return new Rectangle(a.x+Math.max(0,(a.width-2*(COL+2)-6-w)/2),a.y+a.height-86,w,82);}
        boolean hasGlass(){return !hiddenNow();}
        private boolean hiddenNow(){return Winter.flag(s(),"dock.autohide",false)&&!app.editing&&hover==null&&System.currentTimeMillis()-lastHover>1500;}
        double zoom(){return 1;}
        void doubleClick(){}
        void paint(Graphics2D g){
            if(hover!=null)lastHover=System.currentTimeMillis();if(hiddenNow()){g.setColor(new Color(255,255,255,2));g.fillRect(0,0,W,H);g.setColor(new Color(235,245,255,150));g.fillRoundRect(W/2-60,H-10,120,5,5,5);return;}
            var hide=Set.of(s().get("dock.hidden","").split(","));var list=ALL.stream().filter(e->!hide.contains(e.name())).toList();if(list.isEmpty())return;int cell=(W-16)/list.size();for(int i=0;i<list.size();i++){var e=list.get(i);int x=8+i*cell;boolean o=over(x,0,cell,H);float cx=x+cell/2f;if(o){g.setColor(Glass.alpha(th.accent(),46));g.fillRoundRect(x+1,6,cell-2,H-12,22,22);}boolean labels=Winter.flag(s(),"dock.labels",true);Font f=Glass.icon(o?22:19);center(g,e.icon(),f,o?th.accent():th.ink(),cx,labels?H/2f+3:H/2f+9);if(labels)center(g,e.name(),Glass.semi(9.5f),o?th.accent():th.soft(),cx,H/2f+21);hit(x,0,cell,H,()->app.studio(e.page()));}
        }
    }
    private Widgets(){}
    private static final class WeekFields{private final DayOfWeek d;WeekFields(DayOfWeek d){this.d=d;}static WeekFields of(Locale l){return new WeekFields(java.time.temporal.WeekFields.of(l).getFirstDayOfWeek());}DayOfWeek getFirstDayOfWeek(){return d;}}
}
