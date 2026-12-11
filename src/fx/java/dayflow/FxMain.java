package dayflow;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingNode;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javax.swing.SwingUtilities;
/** Optional JavaFX host of the shared desktop UI; not yet verified. */
public final class FxMain extends Application {
    private Desktop desktop;
    @Override public void start(Stage stage)throws Exception {String[] args=getParameters().getRaw().toArray(String[]::new);boolean safe=getParameters().getRaw().contains("--safe-mode");Engine e=new Engine(Main.profile(args,true),true);SwingNode node=new SwingNode();try{SwingUtilities.invokeAndWait(()->{desktop=new Desktop(e,safe);node.setContent(desktop);});}catch(Exception ex){e.close();throw ex;}stage.setTitle("DAYFLOW / JavaFX companion");stage.setScene(new Scene(new StackPane(node),1200,700));stage.setMinWidth(900);stage.setMinHeight(580);stage.iconifiedProperty().addListener((o,a,b)->SwingUtilities.invokeLater(()->desktop.setActive(!b)));stage.show();}
    @Override public void stop()throws Exception{if(desktop!=null)SwingUtilities.invokeAndWait(()->{try{desktop.close();}catch(Exception e){e.printStackTrace();}});}
    public static void main(String[] args){launch(args);}
}
