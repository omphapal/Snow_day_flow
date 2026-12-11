package dayflow;
import java.awt.*;
import java.time.*;
import javax.swing.*;

/** Focused, always-on-top dialogs shared by the desktop widgets and Studio. */
final class Forms {
    static boolean ask(String title,Object body,String... buttons){
        JOptionPane p=new JOptionPane(body,JOptionPane.PLAIN_MESSAGE,JOptionPane.OK_CANCEL_OPTION,null,buttons.length==0?new String[]{"Save","Cancel"}:buttons,null);
        JDialog d=p.createDialog(null,title);d.setIconImage(App.icon(48));d.setAlwaysOnTop(true);d.setVisible(true);d.dispose();Object first=buttons.length==0?"Save":buttons[0];return first.equals(p.getValue());
    }
    static void info(String title,String text){JOptionPane p=new JOptionPane(text,JOptionPane.PLAIN_MESSAGE);JDialog d=p.createDialog(null,title);d.setAlwaysOnTop(true);d.setVisible(true);d.dispose();}
    /** Creates or edits any stored item. Returns true when something was saved. */
    static boolean item(App app,String kind,State.Item old,LocalDate day){
        State s=app.state();boolean event=kind.equals("Event"),task=kind.equals("Task");String date=old==null?day.toString():old.date(),time=event?(date.contains("T")?date.substring(11,16):LocalTime.now().plusHours(1).withMinute(0).toString().substring(0,5)):"";
        JTextField title=new JTextField(old==null?"":old.title(),30),when=new JTextField(date.length()>=10?date.substring(0,10):date),at=new JTextField(time),cat=new JTextField(old==null?"":s.meta(old.id(),"cat"));JTextArea body=new JTextArea(old==null?"":old.body(),task||event?4:11,30);body.setLineWrap(true);body.setWrapStyleWord(true);
        JComboBox<String> prio=new JComboBox<>(new String[]{"Normal","High","Low"});prio.setSelectedItem(old==null||s.meta(old.id(),"prio").isEmpty()?"Normal":s.meta(old.id(),"prio"));JComboBox<String> lead=new JComboBox<>(new String[]{"0","5","10","15","30","60","1440"});lead.setSelectedItem(old==null||s.meta(old.id(),"lead").isEmpty()?"0":s.meta(old.id(),"lead"));
        JPanel f=new JPanel(new GridBagLayout());GridBagConstraints c=new GridBagConstraints();c.insets=new Insets(4,4,4,4);c.fill=GridBagConstraints.HORIZONTAL;c.anchor=GridBagConstraints.NORTHWEST;
        row(f,c,"Title",title);row(f,c,"Date (YYYY-MM-DD)",when);if(event){row(f,c,"Time (HH:MM)",at);row(f,c,"Remind me, minutes before",lead);}if(task){row(f,c,"Priority",prio);row(f,c,"Category",cat);}row(f,c,"Details",new JScrollPane(body));
        while(true){
            SwingUtilities.invokeLater(title::requestFocusInWindow);if(!ask(old==null?"New "+kind.toLowerCase():"Edit "+kind.toLowerCase(),f))return false;
            try{LocalDate d=LocalDate.parse(when.getText().strip());String t=at.getText().strip();String stored=event?LocalDateTime.of(d,LocalTime.parse(t.length()==4?"0"+t:t)).toString():d.toString();
                if(title.getText().isBlank()||title.getText().length()>200||body.getText().length()>100_000)throw new IllegalArgumentException("A title of up to 200 characters is required.");
                return app.change(n->{String id;if(old==null)id=n.add(kind,title.getText(),body.getText(),stored).id();else{id=old.id();n.items.put(id,new State.Item(id,kind,title.getText().strip(),body.getText(),stored,event?old.done()&&stored.equals(old.date()):old.done()));}
                    if(task){n.meta(id,"prio",prio.getSelectedItem().equals("Normal")?"":prio.getSelectedItem().toString());n.meta(id,"cat",cat.getText().strip());}if(event)n.meta(id,"lead",lead.getSelectedItem().equals("0")?"":lead.getSelectedItem().toString());});
            }catch(DateTimeException e){info("Check the date","Use YYYY-MM-DD for dates and HH:MM for times.");}catch(IllegalArgumentException e){info("Not saved yet",e.getMessage());}
        }
    }
    private static void row(JPanel f,GridBagConstraints c,String label,JComponent x){c.gridy++;c.gridx=0;c.weightx=0;f.add(new JLabel(label),c);c.gridx=1;c.weightx=1;f.add(x,c);x.getAccessibleContext().setAccessibleName(label);}
    static void enableMedia(App app){
        JCheckBox audio=new JCheckBox("Also let the snow react to sound (analyses playback in memory only)");
        JPanel p=new JPanel(new BorderLayout(4,10));p.add(new JLabel("<html><body style='width:330px'>DAYFLOW will read the song title, artwork and progress that Windows already shares, and send play, pause and skip.<br><br>No microphone, no recording, nothing is uploaded.</body></html>"));p.add(audio,BorderLayout.SOUTH);
        if(ask("Connect music",p,"Connect","Not now")){app.change(s->{s.put("media.enabled","true");s.put("media.audio",""+audio.isSelected());});if(!app.safe)app.media.start(audio.isSelected());}
    }
}
