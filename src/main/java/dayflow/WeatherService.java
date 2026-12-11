package dayflow;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
/** Explicitly opted-in approximate coordinates; no IP-based inference or account credentials. */
final class WeatherService implements AutoCloseable {
 record Day(String name,int code,int high,int low){}
 record Reading(String temperature,String description,String sun,String status,int code,String humidity,String wind,String updated,List<Day> days){Reading(String status){this("","","",status,-1,"","","",List.of());}static final Reading OFF=new Reading("Weather off");}
 record Place(String name,double lat,double lon){}
 private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"dayflow-weather");t.setDaemon(true);return t;});
 private volatile Reading reading=Reading.OFF;private volatile int generation;private ScheduledFuture<?> scheduled;private String active="";
 Reading get(){return reading;}
 static double coordinate(String input,double max){double v=Double.parseDouble(input.strip());if(!Double.isFinite(v)||Math.abs(v)>max)throw new IllegalArgumentException("Invalid coordinate");return Math.round(v*10)/10.0;}
 static String describe(int code){return code==0?"Clear":code<=3?"Clouds":code<=48?"Fog":code<=67?"Rain":code<=77?"Snow":code<=82?"Showers":code<=86?"Snow showers":"Thunderstorm";}
 private static int num(Object json,String path){return Json.at(json,path) instanceof Double d?(int)Math.round(d):0;}
 private static String time(Object json,String path){return Json.at(json,path) instanceof String s&&s.contains("T")?s.substring(s.indexOf('T')+1):"—";}
 static Reading parse(String text){Object j=Json.parse(text);if(!(Json.at(j,"current.temperature_2m") instanceof Double temp))throw new IllegalArgumentException("Missing temperature");int code=num(j,"current.weather_code");var days=new ArrayList<Day>();for(int i=0;i<4&&Json.at(j,"daily.time."+i) instanceof String d;i++)days.add(new Day(LocalDate.parse(d).getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT,Locale.getDefault()),num(j,"daily.weather_code."+i),num(j,"daily.temperature_2m_max."+i),num(j,"daily.temperature_2m_min."+i)));
  return new Reading(temp+"°C",describe(code),"↑ "+time(j,"daily.sunrise.0")+"  ↓ "+time(j,"daily.sunset.0"),"Open-Meteo · live",code,num(j,"current.relative_humidity_2m")+"%",num(j,"current.wind_speed_10m")+" km/h",LocalTime.now().toString().substring(0,5),days);}
 synchronized void configure(State s,boolean safe){boolean on=!safe&&Winter.flag(s,"weather.enabled",false);String key=on?s.get("weather.lat","")+","+s.get("weather.lon",""):"";if(key.equals(active)&&!key.isEmpty())return;active=key;int gen=++generation;if(scheduled!=null)scheduled.cancel(true);reading=Reading.OFF;if(!on)return;double lat,lon;try{lat=coordinate(s.get("weather.lat",""),90);lon=coordinate(s.get("weather.lon",""),180);}catch(RuntimeException e){reading=new Reading("Choose a city");return;}reading=new Reading("Fetching weather…");scheduled=worker.scheduleWithFixedDelay(()->fetch(lat,lon,gen),0,20,TimeUnit.MINUTES);}
 private static String get(String url)throws Exception{try(var client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()){var r=client.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofInputStream());try(var in=r.body()){byte[] raw=in.readNBytes(65537);if(r.statusCode()!=200||raw.length>65536)throw new java.io.IOException("Unexpected response");return new String(raw,StandardCharsets.UTF_8);}}}
 private void fetch(double lat,double lon,int gen){try{Reading r=parse(get(String.format(Locale.ROOT,"https://api.open-meteo.com/v1/forecast?latitude=%.1f&longitude=%.1f&current=temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m&daily=sunrise,sunset,weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=4",lat,lon)));if(gen==generation)reading=r;}
  catch(Exception e){if(gen==generation){Reading o=reading;reading=o.temperature().isBlank()?new Reading("Weather unavailable · offline"):new Reading(o.temperature(),o.description(),o.sun(),"Offline · last reading",o.code(),o.humidity(),o.wind(),o.updated(),o.days());if(scheduled!=null)worker.schedule(()->{if(gen==generation)fetch(lat,lon,gen);},3,TimeUnit.MINUTES);}}}
 /** City lookup; sends only the typed name. Blocking: call off the event thread. */
 static List<Place> search(String name)throws Exception{Object j=Json.parse(get("https://geocoding-api.open-meteo.com/v1/search?count=8&language=en&name="+URLEncoder.encode(name.strip(),StandardCharsets.UTF_8)));var out=new ArrayList<Place>();if(Json.at(j,"results") instanceof List<?> l)for(Object o:l){String region=Json.at(o,"admin1") instanceof String a?", "+a:"",country=Json.at(o,"country") instanceof String c?", "+c:"";out.add(new Place(Json.at(o,"name")+region+country,Math.round((Double)Json.at(o,"latitude")*10)/10.0,Math.round((Double)Json.at(o,"longitude")*10)/10.0));}return out;}
 public synchronized void close(){generation++;worker.shutdownNow();reading=Reading.OFF;}
}
