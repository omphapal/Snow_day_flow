package dayflow;
import java.util.*;
/** Small strict JSON reader (maps, lists, strings, doubles, booleans, null) and pretty printer. */
final class Json {
    private final String s;private int i,depth;private Json(String s){this.s=s;}
    static Object parse(String s){Json j=new Json(s);Object v=j.value();j.ws();if(j.i!=s.length())throw j.bad("trailing content");return v;}
    /** Path lookup such as "daily.sunrise.0"; null when absent. */
    static Object at(Object o,String path){for(String k:path.split("\\.")){if(o instanceof Map<?,?> m)o=m.get(k);else if(o instanceof List<?> l){int n=Integer.parseInt(k);o=n<l.size()?l.get(n):null;}else return null;}return o;}
    private IllegalArgumentException bad(String m){return new IllegalArgumentException("JSON: "+m+" at character "+i);}
    private void ws(){while(i<s.length()&&" \t\r\n".indexOf(s.charAt(i))>=0)i++;}
    private char peek(){ws();if(i>=s.length())throw bad("unexpected end");return s.charAt(i);}
    private Object value(){if(++depth>200)throw bad("nested too deeply");try{char c=peek();switch(c){
        case '{'->{var m=new LinkedHashMap<String,Object>();i++;if(peek()=='}'){i++;return m;}while(true){if(peek()!='"')throw bad("expected key");String k=string();if(peek()!=':')throw bad("expected ':'");i++;m.put(k,value());char d=peek();i++;if(d=='}')return m;if(d!=',')throw bad("expected ','");}}
        case '['->{var l=new ArrayList<Object>();i++;if(peek()==']'){i++;return l;}while(true){l.add(value());char d=peek();i++;if(d==']')return l;if(d!=',')throw bad("expected ','");}}
        case '"'->{return string();}
        default->{for(var w:new String[]{"true","false","null"})if(s.startsWith(w,i)){i+=w.length();return w.equals("null")?null:(Object)w.equals("true");}int b=i;while(i<s.length()&&"+-.eE0123456789".indexOf(s.charAt(i))>=0)i++;try{return Double.valueOf(s.substring(b,i));}catch(NumberFormatException e){throw bad("unexpected character");}}}}finally{depth--;}}
    private String string(){i++;var b=new StringBuilder();while(true){if(i>=s.length())throw bad("unterminated string");char c=s.charAt(i++);if(c=='"')return b.toString();if(c!='\\'){b.append(c);continue;}c=s.charAt(i++);switch(c){case 'n'->b.append('\n');case 't'->b.append('\t');case 'r'->b.append('\r');case 'b'->b.append('\b');case 'f'->b.append('\f');case 'u'->{b.append((char)Integer.parseInt(s.substring(i,i+4),16));i+=4;}default->b.append(c);}}}
    static String quote(String v){var b=new StringBuilder("\"");for(char c:v.toCharArray())switch(c){case '"'->b.append("\\\"");case '\\'->b.append("\\\\");case '\n'->b.append("\\n");case '\r'->b.append("\\r");case '\t'->b.append("\\t");default->{if(c<32)b.append(String.format("\\u%04x",(int)c));else b.append(c);}}return b.append('"').toString();}
    static String pretty(Object o,String in){String n=in+"  ";return switch(o){case null->"null";case String v->quote(v);case Double d->d==Math.rint(d)&&Math.abs(d)<1e15?Long.toString(d.longValue()):d.toString();case Map<?,?> m->m.isEmpty()?"{}":"{\n"+String.join(",\n",m.entrySet().stream().map(e->n+quote(e.getKey().toString())+": "+pretty(e.getValue(),n)).toList())+"\n"+in+"}";case List<?> l->l.isEmpty()?"[]":"[\n"+String.join(",\n",l.stream().map(e->n+pretty(e,n)).toList())+"\n"+in+"]";default->o.toString();};}
}
