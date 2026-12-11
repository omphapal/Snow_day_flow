package dayflow;

import java.time.*;
import java.util.*;

/** UI-independent state. A single owner serializes mutations and persistence. */
public final class State {
    public record Item(String id, String kind, String title, String body, String date, boolean done) {
        public Item { Objects.requireNonNull(id); Objects.requireNonNull(kind); Objects.requireNonNull(title); Objects.requireNonNull(body); Objects.requireNonNull(date); }
        public Item completed(boolean value) { return new Item(id,kind,title,body,date,value); }
        public Item edited(String title,String body,String date) { return new Item(id,kind,title,body,date,done); }
    }
    final Map<String,Item> items = new LinkedHashMap<>();
    final Map<String,String> settings = new HashMap<>();
    public State copy() { State s=new State(); s.items.putAll(items); s.settings.putAll(settings); return s; }
    public String get(String key,String fallback){return settings.getOrDefault(key,fallback);}
    public void put(String key,String value){settings.put(key,value);}
    public Item add(String kind,String title,String body,String date){
        if(title.isBlank() || title.length()>200 || body.length()>100_000) throw new IllegalArgumentException("Title required (max 200); content max 100,000 characters.");
        Item i=new Item(UUID.randomUUID().toString(),kind,title.strip(),body,date,false); items.put(i.id(),i); return i;
    }
    public List<Item> list(String kind,String query){String q=query.toLowerCase(Locale.ROOT); return items.values().stream().filter(i->i.kind().equals(kind)&&(i.title()+"\n"+i.body()).toLowerCase(Locale.ROOT).contains(q)).sorted(Comparator.comparing(Item::date).thenComparing(Item::title)).toList();}
    public int totalToday(LocalDate date){return (int)items.values().stream().filter(i->i.kind().equals("Task")&&i.date().equals(date.toString())).count();}
    public int doneToday(LocalDate date){return (int)items.values().stream().filter(i->i.kind().equals("Task")&&i.date().equals(date.toString())&&i.done()).count();}
    public long remaining(Instant now){if(paused())return number("focus.paused");return Math.max(0,number("focus.end")-now.getEpochSecond());}
    public long number(String key){try{return Long.parseLong(get(key,"0"));}catch(NumberFormatException e){return 0;}}
    public boolean paused(){return number("focus.paused")>0;}
    public boolean focusing(){return number("focus.end")>0||paused();}
    public boolean onBreak(){return get("focus.kind","focus").equals("break");}
    /** Deadline is absolute while running; pausing stores the exact remaining seconds. */
    public void pauseFocus(Instant now){long r=remaining(now);if(number("focus.end")==0||r<=0)return;put("focus.paused",Long.toString(r));put("focus.end","0");}
    public void resumeFocus(Instant now){if(!paused())return;put("focus.end",Long.toString(now.getEpochSecond()+number("focus.paused")));put("focus.paused","0");}
    public void startBreak(int minutes,Instant now){startFocus(minutes,now);put("focus.kind","break");}
    /** Optional per-item metadata, kept in settings so older DAYFLOW versions still read the profile. */
    public String meta(String id,String key){return get("m."+id+"."+key,"");}
    public void meta(String id,String key,String value){if(value.isBlank())settings.remove("m."+id+"."+key);else put("m."+id+"."+key,value);}
    public void remove(String id){items.remove(id);settings.keySet().removeIf(k->k.startsWith("m."+id+"."));}
    public void complete(String id,boolean value,LocalDate day){Item i=items.get(id);if(i==null)return;items.put(id,i.completed(value));meta(id,"doneOn",value?day.toString():"");}
    public int completedOn(LocalDate day){return (int)items.values().stream().filter(i->i.kind().equals("Task")&&i.done()&&meta(i.id(),"doneOn").equals(day.toString())).count();}
    public boolean habitDone(String id,LocalDate day){return meta(id,"d"+day).equals("1");}
    public int streak(LocalDate today,java.util.function.Predicate<LocalDate> active){LocalDate d=active.test(today)?today:today.minusDays(1);int n=0;while(n<3650&&active.test(d)){n++;d=d.minusDays(1);}return n;}
    public boolean activeOn(LocalDate d){return focusMinutes(d)>0||completedOn(d)>0;}
    public void startFocus(int minutes,Instant now){put("focus.kind","focus");if(paused())throw new IllegalStateException("Resume or reset the current session first.");if(minutes<1||minutes>180)throw new IllegalArgumentException("1–180 minutes");if(number("focus.end")>0)throw new IllegalStateException("Finish or cancel the current session first.");put("focus.end",Long.toString(now.plusSeconds(minutes*60L).getEpochSecond()));put("focus.minutes",Integer.toString(minutes));}
    public boolean finishDue(Instant now,ZoneId zone){long end=number("focus.end"); if(end==0||now.getEpochSecond()<end)return false; if(!onBreak())add("Session",get("focus.minutes","0")+" min focus",get("focus.minutes","0"),Instant.ofEpochSecond(end).atZone(zone).toLocalDate().toString()); boolean wasBreak=onBreak();cancelFocus();put("focus.last",wasBreak?"break":"focus"); return true;}
    public void cancelFocus(){put("focus.end","0");put("focus.minutes","0");put("focus.paused","0");}
    public int focusMinutes(LocalDate date){return items.values().stream().filter(i->i.kind().equals("Session")&&i.date().equals(date.toString())).mapToInt(i->{try{return Integer.parseInt(i.body());}catch(Exception e){return 0;}}).sum();}
}
