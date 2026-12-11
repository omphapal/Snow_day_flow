package dayflow;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;
public final class Main {
    public static Path profile(String[] args,boolean sqlite){for(String a:args)if(a.startsWith("--data="))return Path.of(a.substring(7)).toAbsolutePath().normalize();String local=System.getenv("LOCALAPPDATA");Path base=local==null?Path.of(System.getProperty("user.home"),".dayflow"):Path.of(local,"DAYFLOW");return base.resolve(sqlite?"sqlite":"offline");}
    /** Folder that contains the launcher: the project root in development, the install folder when packaged. */
    static Path home(){try{Path jar=Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());return Files.isRegularFile(jar)?jar.getParent().getParent():Path.of("").toAbsolutePath();}catch(Exception e){return Path.of("").toAbsolutePath();}}
    public static void main(String[] args){Set<String> a=new HashSet<>(Arrays.asList(args));if(!a.contains("--classic")&&!a.contains("--smoke")&&System.getProperty("os.name").startsWith("Windows")){App.launch(args);return;}boolean sqlite=a.contains("--sqlite"),safe=a.contains("--safe-mode");SwingUtilities.invokeLater(()->{try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());Engine engine=new Engine(profile(args,sqlite),sqlite);Desktop desktop=new Desktop(engine,safe);JFrame f=new JFrame("DAYFLOW · Your desktop. Your universe.");f.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);f.setContentPane(desktop);f.setMinimumSize(new Dimension(900,580));f.setSize(1200,700);f.setLocationRelativeTo(null);f.setIconImage(World.still(2,false).getScaledInstance(64,64,Image.SCALE_SMOOTH));f.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){try{desktop.close();}catch(Exception ex){ex.printStackTrace();}f.dispose();}public void windowIconified(WindowEvent e){desktop.setActive(false);}public void windowDeiconified(WindowEvent e){desktop.setActive(true);}});f.setVisible(true);if(a.contains("--smoke")){javax.swing.Timer t=new javax.swing.Timer(1800,e->{f.dispatchEvent(new WindowEvent(f,WindowEvent.WINDOW_CLOSING));});t.setRepeats(false);t.start();}}catch(Exception e){e.printStackTrace();JOptionPane.showMessageDialog(null,e.toString(),"DAYFLOW startup failed",JOptionPane.ERROR_MESSAGE);System.exit(1);}});}
}
