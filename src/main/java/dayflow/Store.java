package dayflow;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import static java.nio.file.StandardCopyOption.*;

public interface Store extends AutoCloseable {
    State load() throws Exception;
    void save(State s) throws Exception;
    default void close() throws Exception {}
    static Properties encode(State s){Properties p=new Properties(); s.settings.forEach((k,v)->p.setProperty("s."+k,v)); for(var i:s.items.values()){String k="i."+i.id()+"."; p.setProperty(k+"kind",i.kind());p.setProperty(k+"title",i.title());p.setProperty(k+"body",i.body());p.setProperty(k+"date",i.date());p.setProperty(k+"done",Boolean.toString(i.done()));}p.setProperty("version","1");return p;}
    static State decode(Properties p) throws IOException {if(!"1".equals(p.getProperty("version")))throw new IOException("Unknown snapshot version");State s=new State();for(String k:p.stringPropertyNames()){if(k.startsWith("s."))s.put(k.substring(2),p.getProperty(k));if(k.startsWith("i.")&&k.endsWith(".kind")){String id=k.substring(2,k.length()-5);String b="i."+id+".";s.items.put(id,new State.Item(id,p.getProperty(k),p.getProperty(b+"title",""),p.getProperty(b+"body",""),p.getProperty(b+"date",""),Boolean.parseBoolean(p.getProperty(b+"done"))));}}return s;}
    static void writeSnapshot(Path path,State s) throws IOException {Path parent=path.toAbsolutePath().getParent();Files.createDirectories(parent);Path tmp=Files.createTempFile(parent,"dayflow-",".tmp");try{try(var out=new FileOutputStream(tmp.toFile())){encode(s).store(out,"DAYFLOW local snapshot v1");out.getFD().sync();}try{Files.move(tmp,path,ATOMIC_MOVE,REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,path,REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}}
    static State readSnapshot(Path path) throws IOException {if(Files.size(path)>64L*1024*1024)throw new IOException("Snapshot exceeds 64 MiB");Properties p=new Properties();try(var in=Files.newInputStream(path)){p.load(in);}return decode(p);}
    final class FileStore implements Store {private final Path path; public FileStore(Path p){path=p;} public State load() throws IOException{return Files.exists(path)?readSnapshot(path):new State();}public void save(State s)throws IOException{writeSnapshot(path,s);}}
    final class Sqlite implements Store {
        private final Connection c;
        public Sqlite(Path path)throws Exception{Files.createDirectories(path.toAbsolutePath().getParent());Class.forName("org.sqlite.JDBC");c=DriverManager.getConnection("jdbc:sqlite:"+path.toAbsolutePath());try(var st=c.createStatement()){st.execute("PRAGMA foreign_keys=ON");st.execute("PRAGMA busy_timeout=5000");try(var r=st.executeQuery("PRAGMA user_version")){if(r.next()&&r.getInt(1)>1)throw new SQLException("Newer database version");}c.setAutoCommit(false);try(var in=Store.class.getResourceAsStream("/db/V1.sql")){if(in==null)throw new IOException("Missing migration");for(String sql:new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).split(";"))if(!sql.isBlank())st.execute(sql);c.commit();}catch(Exception e){c.rollback();throw e;}finally{c.setAutoCommit(true);}}catch(Exception e){c.close();throw e;}}
        public State load()throws SQLException{State s=new State();try(var st=c.createStatement();var r=st.executeQuery("SELECT id,kind,title,body,due,done FROM item")){while(r.next()){var i=new State.Item(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getBoolean(6));s.items.put(i.id(),i);}}try(var st=c.createStatement();var r=st.executeQuery("SELECT key,value FROM setting")){while(r.next())s.put(r.getString(1),r.getString(2));}return s;}
        public void save(State s)throws SQLException{c.setAutoCommit(false);try(var st=c.createStatement();var i=c.prepareStatement("INSERT INTO item VALUES(?,?,?,?,?,?)");var p=c.prepareStatement("INSERT INTO setting VALUES(?,?)")){st.executeUpdate("DELETE FROM item");st.executeUpdate("DELETE FROM setting");for(var x:s.items.values()){i.setString(1,x.id());i.setString(2,x.kind());i.setString(3,x.title());i.setString(4,x.body());i.setString(5,x.date());i.setBoolean(6,x.done());i.addBatch();}i.executeBatch();for(var x:s.settings.entrySet()){p.setString(1,x.getKey());p.setString(2,x.getValue());p.addBatch();}p.executeBatch();c.commit();}catch(SQLException e){c.rollback();throw e;}finally{c.setAutoCommit(true);}}
        public void close()throws SQLException{c.close();}
    }
}
