package dayflow;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.util.*;
import static java.lang.foreign.ValueLayout.*;

/** Minimal Win32 access through the Java 25 Foreign Function API. Only DAYFLOW's own windows are ever modified. */
final class Win {
    private static final Linker LINK=Linker.nativeLinker();
    private static final Arena G=Arena.global();
    private static final Map<String,MethodHandle> HANDLES=new HashMap<>();
    static final long TOPMOST=-1,NOTOPMOST=-2,BOTTOM=1;
    private static final int NOSIZE=1,NOMOVE=2,NOACTIVATE=0x10,FRAMECHANGED=0x20,SHOW=0x40;
    /** Signature letters: i=int, l=handle/long, p=pointer, v=void (first letter is the return type). */
    private static synchronized MethodHandle fn(String dll,String name,String sig){return HANDLES.computeIfAbsent(name,k->{
        MemoryLayout[] args=new MemoryLayout[sig.length()-1];for(int i=1;i<sig.length();i++)args[i-1]=layout(sig.charAt(i));
        var d=sig.charAt(0)=='v'?FunctionDescriptor.ofVoid(args):FunctionDescriptor.of(layout(sig.charAt(0)),args);
        return LINK.downcallHandle(SymbolLookup.libraryLookup(dll,G).find(name).orElseThrow(),d);});}
    private static MemoryLayout layout(char c){return c=='i'?JAVA_INT:c=='l'?JAVA_LONG:ADDRESS;}
    private static long call(String dll,String name,String sig,Object... a){try{Object r=fn(dll,name,sig).invokeWithArguments(a);return r instanceof Number n?n.longValue():0;}catch(Throwable t){throw new IllegalStateException(name+" failed",t);}}
    private static long user(String name,String sig,Object... a){return call("user32",name,sig,a);}
    private static MemorySegment wide(Arena a,String s){return s==null?MemorySegment.NULL:a.allocateFrom(s,java.nio.charset.StandardCharsets.UTF_16LE);}

    static long find(String cls,String title){try(Arena a=Arena.ofConfined()){return user("FindWindowW","lpp",wide(a,cls),wide(a,title));}}
    static long child(long parent,long after,String cls){try(Arena a=Arena.ofConfined()){return user("FindWindowExW","lllpp",parent,after,wide(a,cls),MemorySegment.NULL);}}
    static String className(long h){if(h==0)return "";try(Arena a=Arena.ofConfined()){var b=a.allocate(512);int n=(int)user("GetClassNameW","ilpi",h,b,256);return new String(b.asSlice(0,n*2L).toArray(JAVA_BYTE),java.nio.charset.StandardCharsets.UTF_16LE);}}
    static boolean exists(long h){return h!=0&&user("IsWindow","il",h)!=0;}
    static boolean visible(long h){return user("IsWindowVisible","il",h)!=0;}
    static boolean maximized(long h){return user("IsZoomed","il",h)!=0;}
    static long foreground(){return user("GetForegroundWindow","l");}
    static long next(long h){return user("GetWindow","lli",h,2);}
    static long pid(long h){try(Arena a=Arena.ofConfined()){var p=a.allocate(JAVA_INT);user("GetWindowThreadProcessId","ilp",h,p);return Integer.toUnsignedLong(p.get(JAVA_INT,0));}}
    static int metric(int i){return (int)user("GetSystemMetrics","ii",i);}
    static int[] rect(long h){try(Arena a=Arena.ofConfined()){var r=a.allocate(16);if(user("GetWindowRect","ilp",h,r)==0)return new int[4];return r.toArray(JAVA_INT);}}
    static long style(long h,int idx){return user("GetWindowLongPtrW","lli",h,idx);}
    static void style(long h,int idx,long v){user("SetWindowLongPtrW","llil",h,idx,v);}
    /** Gives keyboard focus to one of our own windows after the user clicked it. */
    static void activate(long h){if(h!=0)user("SetForegroundWindow","il",h);}
    static boolean order(long h,long after){return user("SetWindowPos","illiiiii",h,after,0,0,0,0,NOSIZE|NOMOVE|NOACTIVATE)!=0;}
    /** True when candidate sits lower in z-order than first. */
    static boolean below(long first,long candidate){int guard=0;for(long h=next(first);h!=0&&guard++<3000;h=next(h))if(h==candidate)return true;return false;}
    static boolean isDesktop(String cls){return cls.equals("Progman")||cls.equals("WorkerW");}
    static boolean isShell(String cls){return isDesktop(cls)||cls.startsWith("Shell_")||cls.equals("XamlExplorerHostIslandWindow")||cls.equals("TaskListThumbnailWnd")||cls.equals("MultitaskingViewFrame")||cls.equals("ForegroundStaging")||cls.equals("TopLevelWindowForOverflowXamlIsland");}
    static long progman(){return find("Progman",null);}

    record Attachment(long own,long parent,long icons,long worker,boolean raised,int width,int height){
        /** Empty string when healthy; otherwise the reason the wallpaper has to be recreated. */
        String problem(){
            if(!exists(own))return "wallpaper window destroyed";
            if(!exists(parent)||!exists(icons)||!exists(worker))return "Explorer desktop was recreated";
            if(metric(0)!=width||metric(1)!=height)return "display size changed";
            if(raised&&(!below(icons,own)||!below(own,worker)))return "desktop z-order changed";
            return "";
        }
    }
    /** Places an already-created DAYFLOW window behind the desktop icons, or throws without touching other windows. */
    static Attachment attach(long own)throws Exception{
        long prog=progman();if(own==0)throw new Exception("Wallpaper window not found");if(prog==0)throw new Exception("Explorer desktop not found");
        try(Arena a=Arena.ofConfined()){user("SendMessageTimeoutW","llilliip",prog,0x052C,0xDL,1L,2,1500,a.allocate(8));}
        boolean raised=(style(prog,-20)&0x200000)!=0;long parent=0,icons=0,worker=0;
        for(int i=0;i<15&&parent==0;i++){
            if(raised){icons=child(prog,0,"SHELLDLL_DefView");worker=child(prog,0,"WorkerW");if(icons!=0&&worker!=0&&below(icons,worker))parent=prog;}
            else for(String cls:new String[]{"WorkerW","Progman"}){for(long h=child(0,0,cls);h!=0&&parent==0;h=child(0,h,cls)){long d=child(h,0,"SHELLDLL_DefView");if(d==0)continue;long w=child(0,h,"WorkerW");if(w!=0&&child(w,0,"SHELLDLL_DefView")==0){icons=d;worker=w;parent=w;}}}
            if(parent==0)Thread.sleep(150);
        }
        if(parent==0)throw new Exception("No safe layer behind the desktop icons was found on this Windows build");
        if(pid(parent)!=pid(prog))throw new Exception("Desktop layer belongs to an unexpected process");
        user("ShowWindow","ili",own,0);
        style(own,-16,(style(own,-16)&~0x80000000L)|0x40000000L|0x04000000L);
        style(own,-20,(style(own,-20)&~0x40000L)|0x08000000L|0x80L|0x20L|(raised?0x80000L:0));
        user("SetParent","lll",own,parent);
        if(user("GetParent","ll",own)!=parent)throw new Exception("Windows refused the desktop attachment");
        if(raised)user("SetLayeredWindowAttributes","iliii",own,0,255,2);
        int w=metric(0),h=metric(1);int[] pr=rect(parent);
        user("SetWindowPos","illiiiii",own,raised?icons:0L,-pr[0],-pr[1],w,h,NOACTIVATE|FRAMECHANGED|SHOW);
        var result=new Attachment(own,parent,icons,worker,raised,w,h);String bad=result.problem();if(!bad.isEmpty())throw new Exception("Attachment check failed: "+bad);return result;
    }
    /** {onBattery 0/1, percent or -1}. */
    static int[] power(){try(Arena a=Arena.ofConfined()){var s=a.allocate(12);call("kernel32","GetSystemPowerStatus","ip",s);int p=s.get(JAVA_BYTE,2)&255;return new int[]{s.get(JAVA_BYTE,0)==0?1:0,p>100?-1:p};}}
    /** Total {received, sent} bytes over physical adapters (MIB_IF_ROW2). */
    static long[] network(){try(Arena a=Arena.ofConfined()){var pp=a.allocate(ADDRESS);if(call("iphlpapi","GetIfTable2","ip",pp)!=0)return new long[2];var head=pp.get(ADDRESS,0);try{int n=head.reinterpret(8).get(JAVA_INT,0);var t=head.reinterpret(8+1352L*n);long in=0,out=0;for(int i=0;i<n;i++){long o=8+1352L*i;if((t.get(JAVA_BYTE,o+1152)&3)!=1)continue;in+=t.get(JAVA_LONG,o+1208);out+=t.get(JAVA_LONG,o+1280);}return new long[]{in,out};}finally{call("iphlpapi","FreeMibTable","vp",head);}}}
    private Win(){}
}
