package dayflow;
import java.nio.file.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
/** Verifies presentation only. Native Explorer attachment is NOT exercised here. */
public class WallpaperPresentationTest {
 public static void main(String[] args)throws Exception {
  Path dir=Files.createTempDirectory("dayflow-wallpaper-test");
  try { SwingUtilities.invokeAndWait(()->{try(Desktop d=new Desktop(new Engine(dir,false),true)){
    d.wallpaperPresentation();d.setSize(1366,768);d.doLayout();
    for(Component c:d.getComponents())if(c.isVisible())throw new AssertionError("Application chrome still visible");
    BufferedImage image=new BufferedImage(1366,768,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();d.paint(g);g.dispose();
    if(image.getRGB(300,300)==image.getRGB(900,500))throw new AssertionError("Wallpaper did not paint distinct pixels");
    System.out.println("PASS: background presentation hides app chrome and paints scene");
  }catch(Exception ex){throw new RuntimeException(ex);}}); }
  finally {try(var files=Files.walk(dir)){for(var file:files.sorted(java.util.Comparator.reverseOrder()).toList())Files.deleteIfExists(file);}}
  System.exit(0);
 }
}
