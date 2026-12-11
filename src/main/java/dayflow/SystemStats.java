package dayflow;
import java.io.File;
import java.lang.management.ManagementFactory;
/** Real machine readings from the JVM and Win32; sampled only while the widget is visible. */
final class SystemStats {
    private final com.sun.management.OperatingSystemMXBean os=(com.sun.management.OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean();
    double cpu,ram,disk,down,up;int battery=-1;boolean onBattery,ready;private long[] last;private long lastAt;
    void sample(){try{
        double c=os.getCpuLoad();if(c>=0)cpu=c;ram=1-os.getFreeMemorySize()/(double)os.getTotalMemorySize();File f=new File(System.getenv().getOrDefault("SystemDrive","C:")+"\\");disk=f.getTotalSpace()==0?0:1-f.getUsableSpace()/(double)f.getTotalSpace();
        int[] p=Win.power();onBattery=p[0]==1;battery=p[1];long[] n=Win.network();long now=System.nanoTime();if(last!=null){double s=(now-lastAt)/1e9;down=Math.max(0,(n[0]-last[0])/s);up=Math.max(0,(n[1]-last[1])/s);}last=n;lastAt=now;ready=true;
    }catch(RuntimeException e){ready=false;}}
    static String rate(double b){return b>1e6?String.format("%.1f MB/s",b/1e6):String.format("%.0f KB/s",b/1e3);}
}
