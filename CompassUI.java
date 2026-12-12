import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.nio.file.*;
import java.io.*;

public class CompassUI {
    final Main app = new Main(Path.of("cp_compass.save"));
    final JFrame frame = new JFrame("CP Compass  /  C practice");
    final JTabbedPane tabs = new JTabbedPane();
    final JPanel dashboard = new JPanel(new GridLayout(0,1,0,6));
    final JTextArea history = area(), plan = area(), progress = area(), hints = area(), source = area();
    final JComboBox<String> filter = new JComboBox<>(), topic = new JComboBox<>();
    final JLabel summary = new JLabel();
    final JPanel questions = new JPanel(new GridLayout(0,1,0,10));
    final Map<String,Integer> answers = new HashMap<>();
    final Color teal = new Color(0x006B63);
    static JTextArea area(){
        var text=new JTextArea();
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setMargin(new Insets(15,18,15,18));
        text.setFont(new Font("Segoe UI",Font.PLAIN,16));
        return text;
    }
    static JButton button(String name,Runnable click){
        JButton b=new JButton(name);
        b.addActionListener(e -> click.run());
        b.setFocusPainted(false);
        return b;
    }
    static JPanel panel(Component top, Component body){
        JPanel p=new JPanel(new BorderLayout(8,10));
        p.setBorder(BorderFactory.createEmptyBorder(12,16,14,16));
        p.add(top,BorderLayout.NORTH);
        p.add(new JScrollPane(body));
        return p;
    }
    void replace(boolean demo){
        String msg=demo?"Replace this history with 24 example answers?":"Clear all attempts and starting scores?";
        if(JOptionPane.showConfirmDialog(frame,msg,"Practice history",JOptionPane.YES_NO_OPTION)!=0)return;
        try {
            if(demo) app.loadDemo(); else app.reset();
            filter.setSelectedIndex(0);
            refresh(); showQuestions(); tabs.setSelectedIndex(0);
        } catch(IOException ex){error(ex);}
    }
    void error(Exception e){JOptionPane.showMessageDialog(frame,e.getMessage(),"Could not complete action",JOptionPane.ERROR_MESSAGE);}
    void history(){
        var rows=PracticeHistory.filter(app.attempts(),filter.getSelectedIndex()==0?null:(String)filter.getSelectedItem());
        StringBuilder s=new StringBuilder();
        for(int i=rows.size()-1;i>=0;i--){
            var a=rows.get(i);
            s.append(a.correct()?"Correct":"Try again").append("    /    ").append(a.topicId()).append("    /    ").append(a.problemTitle()).append("\n\n");
        }
        history.setText(rows.isEmpty()?"Take a quiz or load the demo student to see your answers here.":s.toString());
        history.setCaretPosition(0);
    }
    void refresh(){
        history();
        dashboard.removeAll();
        var data=SkillMastery.calculateMastery(app.attempts(),PracticeHistory.ALL);
        var scores=Course.scores(data);
        int total=app.attempts().size();
        long correct=app.attempts().stream().filter(PracticeHistory.Attempt::correct).count();
        summary.setText(total==0?"Start with Variables. Choose Practice for three questions.":String.format("%d attempts     /     %d correct     /     %.1f%% accuracy",total,correct,100.0*correct/total));
        for(var t:Course.topics){
            String id=t.id();
            var m=data.get(id);
            JPanel row=new JPanel(new GridLayout(1,5,12,0));
            row.setBackground(Color.WHITE);
            row.setBorder(BorderFactory.createEmptyBorder(5,10,5,10));
            row.add(new JLabel(id));
            row.add(new JLabel(m.attemptCount()+" attempts"));
            var bar=new JProgressBar();
            bar.setForeground(teal); bar.setStringPainted(true);
            bar.setValue(scores.getOrDefault(id,0));
            bar.setString(m.score().isEmpty()?"N/A":String.format("%.1f%%",m.score().getAsDouble()));
            row.add(bar); row.add(new JLabel(m.status()));
            row.add(button("Practice",()->{topic.setSelectedItem(id);tabs.setSelectedIndex(2);}));
            dashboard.add(row);
        }
        dashboard.revalidate(); dashboard.repaint();
        StringBuilder path=new StringBuilder("NEXT STEPS    /    Aim for 70% to clear each study step.\n\n");
        var steps=LearningPath.generatePath(scores,Course.topics);
        if(steps.isEmpty())path.append("All topics reached the study target.");
        for(var step:steps)path.append(step.topicId()).append("    ").append(step.reason()).append("\n\n");
        path.append("\nC FUNDAMENTALS\nVariables → Conditions → Loops\nVariables → Arrays → Strings\nVariables → Functions\n\nALGORITHM MAP\n")
            .append(CPCompass.skillGraph(scores,false,false)).append("\n\nALGORITHM GAPS\n").append(CPCompass.gapAnalysis(scores));
        plan.setText(path.toString());plan.setCaretPosition(0);
        StringBuilder changes=new StringBuilder("Starting score → current score    /    pp means percentage points\n\n");
        for(var c:PracticeQuiz.compare(Course.scores(app.baselineMastery()),scores,Course.topics))
            changes.append(c.display()).append("\n\n");
        progress.setText(changes.toString());progress.setCaretPosition(0);
    }
    void showQuestions(){
        answers.clear(); questions.removeAll();
        for(var q:Course.bank)if(q.topicId().equals(topic.getSelectedItem())){
            var box=new JPanel(new GridLayout(0,1));
            box.setBorder(BorderFactory.createEmptyBorder(5,12,5,12));
            box.add(new JLabel(q.title()));
            var group=new ButtonGroup();
            for(int i=0;i<4;i++){
                int choice=i;
                var radio=new JRadioButton(q.options().get(i));
                radio.addActionListener(e->answers.put(q.id(),choice));
                group.add(radio); box.add(radio);
            }
            questions.add(box);
        }
        questions.revalidate();questions.repaint();
    }
    void submit(){
        if(answers.size()!=3){JOptionPane.showMessageDialog(frame,"Choose one answer for each of the three questions.");return;}
        try {
            var r=Course.submit(app,(String)topic.getSelectedItem(),answers);
            refresh();showQuestions();
            JOptionPane.showMessageDialog(frame,r.correct()+" of 3 correct. Your dashboard has been updated.\n\n"+String.join("\n",r.explanations()),"Answers explained",JOptionPane.INFORMATION_MESSAGE);
        }catch(IOException | IllegalArgumentException ex){error(ex);}
    }
    void open(){
        try{app.restore();}catch(IOException ex){error(ex);}
        filter.addItem("All topics");
        for(var t:Course.topics){filter.addItem(t.id());topic.addItem(t.id());}
        filter.addActionListener(e->history());topic.addActionListener(e->showQuestions());
        var header=new JPanel(new BorderLayout());
        header.setBackground(teal);header.setBorder(BorderFactory.createEmptyBorder(15,22,15,22));
        JLabel title=new JLabel("CP Compass    /    Learn C");
        title.setForeground(Color.WHITE);title.setFont(new Font("Segoe UI",Font.BOLD,24));
        header.add(title);
        var tools=new JPanel();tools.setOpaque(false);
        tools.add(button("Load demo student",()->replace(true)));tools.add(button("Reset",()->replace(false)));
        header.add(tools,BorderLayout.EAST);
        summary.setFont(new Font("Segoe UI",Font.BOLD,17));
        tabs.add("Dashboard",panel(summary,dashboard));
        tabs.add("History",panel(filter,history));
        var quiz=panel(topic,questions);
        quiz.add(button("Check my answers",this::submit),BorderLayout.SOUTH);
        tabs.add("Quiz",quiz);
        tabs.add("Study plan",new JScrollPane(plan));tabs.add("Progress",new JScrollPane(progress));
        source.setEditable(true);source.setFont(new Font("Monospaced",Font.PLAIN,15));
        var review=panel(new JLabel("Paste C code below to check for repeated patterns."),source);
        review.add(button("Review my code",()->{
            var notes=CodeReview.review(source.getText());
            hints.setText(notes.isEmpty()?"No repeated patterns detected.":String.join("\n",notes.stream().map(n->"Line "+n.firstLine()+": "+n.action()+"  "+n.reason()).toList()));
        }),BorderLayout.SOUTH);
        var split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,review,new JScrollPane(hints));split.setResizeWeight(.7);
        tabs.add("C code tips",split);
        frame.add(header,BorderLayout.NORTH);frame.add(tabs);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(970,740);frame.setLocationRelativeTo(null);
        refresh();showQuestions();frame.setVisible(true);
    }
    public static void main(String[] args){SwingUtilities.invokeLater(()->new CompassUI().open());}
}
