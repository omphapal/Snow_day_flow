package dayflow;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.*;
/** DAYFLOW 6 logic and rendering checks. Live Explorer behaviour is verified separately (docs/TEST_REPORT.md). */
public final class DesktopTest {
 static int n;static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("PASS: "+name);n++;}
 public static void main(String[] a)throws Exception{
  Path dir=Files.createTempDirectory("dayflow6-");Instant t=Instant.parse("2026-01-01T10:00:00Z");LocalDate d=LocalDate.parse("2026-01-01");int[] fired={0};String id;
  try(Engine e=new Engine(dir,false)){e.onChange(()->fired[0]++);e.update(s->s.startFocus(25,t));check(fired[0]==1,"listeners fire after a saved change");
   e.update(s->s.pauseFocus(t.plusSeconds(60)));check(e.state().paused()&&e.state().remaining(t.plusSeconds(9999))==1440,"paused focus keeps its remaining time");check(!e.tick(t.plusSeconds(99999)),"paused focus never completes");
   try{e.update(s->s.startFocus(5,t));throw new AssertionError("second session");}catch(IllegalStateException x){check(e.state().paused(),"rejected change leaves state untouched");}
   e.update(s->s.resumeFocus(t.plusSeconds(5000)));check(e.state().remaining(t.plusSeconds(5000))==1440,"resume restores the deadline");check(e.tick(t.plusSeconds(6441))&&e.state().list("Session","").size()==1,"resumed session is recorded once");
   e.update(s->s.startBreak(5,t));check(e.tick(t.plusSeconds(400))&&e.state().list("Session","").size()==1,"a break is not counted as focus");
   e.update(s->s.add("Task","Ship",""," ".strip().isEmpty()?d.toString():""));id=e.state().list("Task","").getFirst().id();e.update(s->{s.meta(id,"prio","High");s.complete(id,true,d);});check(e.state().completedOn(d)==1&&e.state().streak(d,e.state()::activeOn)==1,"completion day and streak");
   e.backup(dir.resolve("b.properties"));}
  try(Engine e=new Engine(dir,false)){check(e.state().meta(id,"prio").equals("High"),"task metadata survives restart");e.update(s->s.remove(id));check(e.state().meta(id,"prio").isEmpty(),"deleting removes metadata");e.restore(dir.resolve("b.properties"));check(e.state().list("Task","").size()==1,"restore brings the task back");}
  Object j=Json.parse("{\"a\":[1,{\"b\":\"x\\u00e9\\n\"}],\"c\":null}");check("xé\n".equals(Json.at(j,"a.1.b"))&&Json.at(j,"a.9")==null,"JSON reader");for(String bad:new String[]{"{","[1,]","{\"a\" 1}","\"x"})try{Json.parse(bad);throw new AssertionError(bad);}catch(IllegalArgumentException x){}check(true,"malformed JSON rejected");check(Json.parse(Json.pretty(j,"")).equals(j),"JSON pretty print round trip");
  var w=WeatherService.parse("{\"current\":{\"temperature_2m\":21.4,\"weather_code\":2,\"relative_humidity_2m\":40,\"wind_speed_10m\":7.2},\"daily\":{\"time\":[\"2026-01-01\",\"2026-01-02\"],\"sunrise\":[\"2026-01-01T07:00\"],\"sunset\":[\"2026-01-01T18:00\"],\"weather_code\":[1,71],\"temperature_2m_max\":[22,3],\"temperature_2m_min\":[10,-2]}}");check(w.humidity().equals("40%")&&w.days().size()==2&&w.days().get(1).low()==-2,"weather forecast parsing");
  Scene sc=new Scene();State s=new State();sc.configure(s);BufferedImage one=sc.frame(640,360,1,AudioDSP.Levels.ZERO,null);int before=one.getRGB(400,60);check(one.getWidth()==640&&(before&0xffffff)!=0,"winter scene renders at screen size");
  int diff=0;int[] p1=one.getRGB(0,0,640,360,null,0,640);sc.frame(640,360,1.3,new AudioDSP.Levels(.5,.8,.4,.4),new float[32]);int[] p2=one.getRGB(0,0,640,360,null,0,640);for(int i=0;i<p1.length;i++)if(p1[i]!=p2[i])diff++;check(diff>300,"scene animates between frames");
  for(String v:new String[]{"Moon halo","Spectrum","Liquid waves","Aurora waves","Particles","Ice crystals","Lighting"}){s.put("winter.viz",v);sc.configure(s);float[] b=new float[32];java.util.Arrays.fill(b,.6f);sc.frame(640,360,2+n*.2,new AudioDSP.Levels(.5,.8,.4,.4),b);}check(true,"every visualizer mode renders");
  s.put("winter.density","not a number");s.put("scene","99");sc.configure(s);sc.frame(320,200,9,AudioDSP.Levels.ZERO,null);check(sc.params().density()==170&&sc.params().scene()==4,"corrupt settings fall back safely");
  BufferedImage g=Glass.panel(sc,10,10,120,80,1,66,false,22);check((g.getRGB(60,40)>>>24)>230&&(g.getRGB(0,0)>>>24)<60,"glass panel is solid inside, clear at the corner");int c=g.getRGB(60,40);double lum=((c>>16&255)*.3+(c>>8&255)*.59+(c&255)*.11);check(lum>150,"light glass keeps dark text readable (luminance "+(int)lum+")");
  var f=AudioDSP.frame(new short[2048],48000);check(f.bands().length==32&&f.bands()[5]==0,"visualizer bands are silent for silence");
  MediaBridge mb=new MediaBridge();AudioDSP.Levels lv=AudioDSP.Levels.ZERO;for(int i=0;i<400;i++)lv=mb.autoGain(new AudioDSP.Levels(.01,.02,.01,.005),new float[32]);check(lv.bass()>.5&&lv.treble()<lv.bass(),"quiet audio is amplified, proportions kept");check(mb.autoGain(AudioDSP.Levels.ZERO,new float[32]).rms()==0,"auto gain never amplifies silence");
  System.out.println("TOTAL "+n+" DAYFLOW 6 checks passed");System.exit(0);
 }
}
