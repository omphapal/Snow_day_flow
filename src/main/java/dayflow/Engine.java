package dayflow;
import java.nio.file.*;
import java.nio.channels.*;
import java.time.*;
import java.util.function.Consumer;
public final class Engine implements AutoCloseable {
    public final Path directory; public final String mode; private final Store store; private final FileChannel channel; private final FileLock lock; private State state; private final java.util.List<Runnable> listeners=new java.util.concurrent.CopyOnWriteArrayList<>();
    /** Called after every persisted change so wallpaper, widgets and Studio share one state. */
    public void onChange(Runnable r){listeners.add(r);} public void removeListener(Runnable r){listeners.remove(r);} private void fire(){for(Runnable r:listeners)r.run();}
    public Engine(Path path, boolean sqlite)throws Exception{directory=path;mode=sqlite?"SQLite":"Offline file";Files.createDirectories(path);channel=FileChannel.open(path.resolve("instance.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);FileLock l=null;Store s=null;try{l=channel.tryLock();if(l==null)throw new IllegalStateException("DAYFLOW is already running for this profile.");s=sqlite?new Store.Sqlite(path.resolve("dayflow.db")):new Store.FileStore(path.resolve("dayflow.properties"));state=s.load();}catch(Exception e){if(s!=null)s.close();if(l!=null)l.release();channel.close();throw e;}lock=l;store=s;}
    public State state(){return state;}
    public void update(Consumer<State> change)throws Exception{State next=state.copy();change.accept(next);store.save(next);state=next;fire();}
    public boolean tick(Instant now)throws Exception{if(state.number("focus.end")>0&&state.remaining(now)==0){update(s->s.finishDue(now,ZoneId.systemDefault()));return true;}return false;}
    public void backup(Path path)throws Exception{Store.writeSnapshot(path,state);}
    public void restore(Path path)throws Exception{State candidate=Store.readSnapshot(path);store.save(candidate);state=candidate;fire();}
    public void close()throws Exception{try{store.close();}finally{try{lock.release();}finally{channel.close();}}}
}
