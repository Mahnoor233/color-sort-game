import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.List;

class ColourTubeGame extends JFrame {
    public void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            ColourTubeGame game = new ColourTubeGame();
            game.setTitle("Cascade Colour Game");
            game.setVisible(true);
        });
    }

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    private final GameController controller;
    private final GameView gameView;
    private final MenuPanel menuPanel; // just declare, don't initialize here

    public ColourTubeGame() {
        setTitle("Cascade Colour Game");
        validate();
        repaint();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(700, 520));
        setSize(1000, 700);
        setLocationRelativeTo(null);

        GameModel model = new GameModel();
        controller = new GameController(model);

        gameView = new GameView(model, controller);
        controller.setView(gameView);

        menuPanel = new MenuPanel(); // now safe, controller exists

        root.add(menuPanel, "menu");
        root.add(gameView, "game");
        add(root);

        cards.show(root, "menu");
    }

private class MenuPanel extends JPanel {
    private JLabel backgroundLabel;
    private float alpha = 0f;  // for button fade-in
    private javax.swing.Timer animationTimer;
    private Color startLeft = new Color(120, 80, 180);
    private Color startRight = new Color(200, 90, 220);
    private Color endLeft = new Color(80, 200, 180);
    private Color endRight = new Color(220, 200, 90);
    private float t = 0f; // animation progress

    public MenuPanel() {
        setLayout(new GridBagLayout());
        ImageIcon bgGif = new ImageIcon("C:\\"); // put your GIF file in project
        backgroundLabel = new JLabel(bgGif);
        backgroundLabel.setBounds(0, 0, 1000, 700); // fill panel size
        add(backgroundLabel);

        setOpaque(false); // we paint our own background

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(10, 10, 10, 10);
        c.gridx = 0;
        c.gridy = 0;

        JLabel title = new JLabel("Cascade Colour Game", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 36));
        title.setForeground(Color.WHITE);
        add(title, c);

        c.gridy++;
        JButton start = new JButton("Start New Game");
        start.addActionListener(e -> {
            SoundPlayer.playSound("/sound/button_click.wav",10f);   // <-- click sound
            controller.startNewGame();
            cards.show(root, "game");
        });
        start.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        start.addActionListener(e -> {
            controller.startNewGame();
            cards.show(root, "game");
        });
        start.setOpaque(false);
        start.setContentAreaFilled(false);
        start.setForeground(Color.WHITE);
        start.setVisible(false); // start hidden for fade-in
        add(start, c);

        c.gridy++;
        JButton load = new JButton("Load Saved Game");
        load.addActionListener(e -> {
            SoundPlayer.playSound("/sound/button_click.wav",10f);   // <-- click sound
            try {
                controller.loadGame();
                cards.show(root, "game");
            } catch (GameSaveException ex) {
                JOptionPane.showMessageDialog(this, "Load failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        load.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        load.addActionListener(e -> {
            try {
                controller.loadGame();
                cards.show(root, "game");
            } catch (GameSaveException ex) {
                JOptionPane.showMessageDialog(this, "Load failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        load.setOpaque(false);
        load.setContentAreaFilled(false);
        load.setForeground(Color.WHITE);
        load.setVisible(false);
        add(load, c);

        c.gridy++;
        JButton exit = new JButton("Exit");
        exit.addActionListener(e -> {
            SoundPlayer.playSound("/sound/button_click.wav",10f);   // <-- click sound
            System.exit(0);
        });
        exit.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        exit.addActionListener(e -> System.exit(0));
        exit.setOpaque(false);
        exit.setContentAreaFilled(false);
        exit.setForeground(Color.WHITE);
        exit.setVisible(false);
        add(exit, c);

        // Animate background and fade-in buttons
        animationTimer = new javax.swing.Timer(40, e -> animate(start, load, exit));
        animationTimer.start();
    }
    // Put THESE at the top of MenuPanel class (NOT inside any method)
    private boolean menuSoundPlayed = false;
    private boolean buttonAppearSoundPlayed = false;

    private void animate(JButton start, JButton load, JButton exit) {

        // Play menu open sound ONCE
        if (!menuSoundPlayed) {
            SoundPlayer.playSound("/sound/menu_start.wav", 0.5f);  // 30% volume
            menuSoundPlayed = true;
        }

        // Animate gradient color (ping-pong)
        t += 0.01f;
        if (t > 1f) t = 0f;

        // Fade-in buttons slowly
        alpha += 0.005f;
        alpha = Math.min(alpha, 1f);

        // Play button appear sound ONCE when fade begins
        if (alpha > 0.1f && !buttonAppearSoundPlayed) {
            SoundPlayer.playSound("/sound/button_appear.wav");
            buttonAppearSoundPlayed = true;
        }

        // Button visibility
        start.setVisible(alpha > 0.1f);
        load.setVisible(alpha > 0.2f);
        exit.setVisible(alpha > 0.3f);

        // Fade text color opacity
        start.setForeground(new Color(1f, 1f, 1f, alpha));
        load.setForeground(new Color(1f, 1f, 1f, alpha));
        exit.setForeground(new Color(1f, 1f, 1f, alpha));

        repaint();
    }


    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        int w = getWidth(), h = getHeight();

        // Interpolate colors for animation
        Color left = blendColors(startLeft, endLeft, (float)Math.abs(Math.sin(t * Math.PI)));
        Color right = blendColors(startRight, endRight, (float)Math.abs(Math.sin(t * Math.PI)));

        g2.setPaint(new GradientPaint(0, 0, left, w, h, right));
        g2.fillRect(0, 0, w, h);

        g2.dispose();
        super.paintComponent(g);
    }

    private Color blendColors(Color c1, Color c2, float ratio) {
        int r = (int)(c1.getRed() * (1 - ratio) + c2.getRed() * ratio);
        int g = (int)(c1.getGreen() * (1 - ratio) + c2.getGreen() * ratio);
        int b = (int)(c1.getBlue() * (1 - ratio) + c2.getBlue() * ratio);
        return new Color(r, g, b);
    }
}

static class GameModel implements Serializable, Saveable {
    private static final long serialVersionUID = 1L;

    private int level = 1;
    private int tubeCapacity = 4;
    private List<TubeState> tubes = new ArrayList<>();
    private List<Color> palette = new ArrayList<Color>();
    private int expectedGroups = 0;
    private int hintsLeft = 3;

    public int getHintsLeft() { return hintsLeft; }

    public void useHint() {
        if (hintsLeft > 0) hintsLeft--;
    }

    public void resetHints() { hintsLeft = 3; }


    public GameModel() {
        initPalette();
        prepareLevel(1);
    }

    private void initPalette() {
        palette.clear();
        palette.add(new Color(0xE74C3C)); // red
        palette.add(new Color(0xF39C12)); // orange
        palette.add(new Color(0xF1C40F)); // yellow
        palette.add(new Color(0x2ECC71)); // green
        palette.add(new Color(0x3498DB)); // blue
        palette.add(new Color(0x9B59B6)); // purple
    }

    public void prepareLevel(int lvl) {
        this.level = Math.max(1, lvl);
        int colorCount = Math.min(2 + (this.level - 1), palette.size());

        // ALWAYS 2 empty tubes
        int tubeCount = colorCount + 2;

        this.expectedGroups = colorCount;

        tubes.clear();
        for (int i = 0; i < tubeCount; i++) {
            tubes.add(new TubeState(tubeCapacity, i));
        }

        List<Color> items = new ArrayList<>();
        for (int i = 0; i < colorCount; i++) {
            for (int k = 0; k < tubeCapacity; k++) items.add(palette.get(i));
        }
        Collections.shuffle(items, new Random());

        int idx = 0;
        for (int t = 0; t < colorCount && idx < items.size(); t++) {
            TubeState tube = tubes.get(t);
            while (!tube.isFull() && idx < items.size()) tube.push(items.get(idx++));
        }

        resetHints();
    }

    public int getLevel() { return level; }
    public int getTubeCapacity() { return tubeCapacity; }
    public List<TubeState> getTubes() { return Collections.unmodifiableList(tubes); }

    public boolean canPour(int src, int dst) {
        if (src < 0 || dst < 0 || src >= tubes.size() || dst >= tubes.size()) return false;
        TubeState s = tubes.get(src), d = tubes.get(dst);

        if (s.isEmpty()) return false;
        if (d.isFull()) return false;

        Color top = s.peek();
        if (!d.isEmpty() && !d.peek().equals(top)) return false;

        int movable = s.countTopSame();
        int space = d.remaining();
        return Math.min(movable, space) > 0;
    }

    public boolean pour(int src, int dst) {
        if (!canPour(src, dst)) return false;
        TubeState s = tubes.get(src), d = tubes.get(dst);
        int movable = s.countTopSame(), space = d.remaining();
        int toMove = Math.min(movable, space);
        for (int i = 0; i < toMove; i++) d.push(s.pop());
        return true;
    }

    public boolean isCompleted() {
        int fullUniform = 0;
        for (TubeState t : tubes) {
            if (t.size() != tubeCapacity) continue;
            List<Color> e = t.getElements();
            boolean uni = true;
            Color f = e.get(0);
            for (Color c : e) if (!c.equals(f)) uni = false;
            if (uni) fullUniform++;
        }
        return fullUniform >= expectedGroups;
    }

    public void nextLevel() { prepareLevel(level + 1); }

    @Override
    public void saveTo(Path path) throws GameSaveException {
        try (ObjectOutputStream o = new ObjectOutputStream(Files.newOutputStream(path))) {
            o.writeObject(this);
        } catch (Exception e) { throw new GameSaveException("Could not save: " + e, e); }
    }

    @Override
    public GameModel loadFrom(Path path) throws GameSaveException {
        try (ObjectInputStream o = new ObjectInputStream(Files.newInputStream(path))) {
            return (GameModel) o.readObject();
        } catch (Exception e) { throw new GameSaveException("Could not load: " + e, e); }
    }
}

interface Saveable {
    void saveTo(Path path) throws GameSaveException;
    GameModel loadFrom(Path path) throws GameSaveException;
}

static class GameSaveException extends Exception {
    public GameSaveException(String m) { super(m); }
    public GameSaveException(String m, Throwable c) { super(m, c); }
}

// ----------------------- TubeState -----------------------
static class TubeState implements Serializable {
    private final int capacity, index;
    private final ArrayList<Color> elems = new ArrayList<>();

    TubeState(int capacity, int index) {
        this.capacity = capacity;
        this.index = index;
    }

    void push(Color c) {
        if (elems.size() < capacity) elems.add(c);
    }

    Color pop() {
        return elems.isEmpty() ? null : elems.remove(elems.size() - 1);
    }

    Color peek() {
        return elems.isEmpty() ? null : elems.get(elems.size() - 1);
    }

    boolean isEmpty() {
        return elems.isEmpty();
    }

    boolean isFull() {
        return elems.size() >= capacity;
    }

    int size() {
        return elems.size();
    }

    int remaining() {
        return capacity - elems.size();
    }

    int getCapacity() {
        return capacity;
    }

    List<Color> getElements() {
        return Collections.unmodifiableList(elems);
    }

    int getIndex() {
        return index;
    }

    int countTopSame() {
        if (elems.isEmpty()) return 0;
        Color top = peek();
        int c = 0;
        for (int i = elems.size() - 1; i >= 0; i--) {
            if (elems.get(i).equals(top)) c++;
            else break;
        }
        return c;
    }
}
// ----------------------- Controller -----------------------
class GameController {
    private GameModel model;
    private GameView view;
    private final Deque<byte[]> undoStack = new ArrayDeque<>();
    private final Path savePath = Paths.get(System.getProperty("user.home"), "colourtube_save.dat");

    GameController(GameModel model){
        this.model=model;
        pushUndo();
    }

    public void setView(GameView v){this.view=v;}

    public void startNewGame(){
        this.model=new GameModel();
        if(view!=null) view.setModel(model);
        undoStack.clear();
        pushUndo();
        if(view!=null){
            view.startLevelTimer();  // TIMER
            view.repaint();
        }
    }

    public void startLevel(int level){
        model.prepareLevel(level);
        pushUndo();
        if(view!=null){
            view.setModel(model);
            view.startLevelTimer();  // TIMER
            view.repaint();
        }
    }

    public void nextLevel(){
        model.nextLevel();
        pushUndo();
        if(view!=null){
            view.setModel(model);
            view.startLevelTimer();  // TIMER
            view.repaint();
        }
    }
    public void selectAndMaybePour(int srcIdx, int dstIdx) {
        try {
            // Check if the pour is possible
            if (!model.canPour(srcIdx, dstIdx)) {
                TubeState s = model.getTubes().get(srcIdx);
                TubeState d = model.getTubes().get(dstIdx);

                if (!s.isEmpty() && !d.isEmpty() && !s.peek().equals(d.peek())) {
                    JOptionPane.showMessageDialog(view,
                            "Top colors do not match! Transfer not allowed!",
                            "Colour Mismatch",
                            JOptionPane.WARNING_MESSAGE);
                }
                return;
            }

            // Play the pour sound first
            SoundPlayer.playSound("/sound/pour.wav");

            // Perform the pour
            if (model.pour(srcIdx, dstIdx)) {
                pushUndo();
            }

            // Check for level completion
            if (model.isCompleted() && view != null) {
                view.triggerCelebration();  // This can also play a win sound inside
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(view,
                    "Error: " + e.getMessage(),
                    "Exception",
                    JOptionPane.ERROR_MESSAGE);
        }

        // Repaint the view after any action
        if (view != null) {
            view.repaint();
        }
    }



    public void saveGame() throws GameSaveException { model.saveTo(savePath);
    }

    public void loadGame() throws GameSaveException {
        GameModel m=model.loadFrom(savePath);
        this.model=m;
        if(view!=null) view.setModel(m);
        undoStack.clear();
        pushUndo();
        if(view!=null){
            view.startLevelTimer();   // TIMER
            view.repaint();
        }
    }

    private void pushUndo(){
        try(ByteArrayOutputStream bos=new ByteArrayOutputStream();
            ObjectOutputStream o=new ObjectOutputStream(bos)){
            o.writeObject(model);
            undoStack.push(bos.toByteArray());
            if(undoStack.size()>40) undoStack.removeLast();
        }catch(Exception ignore){}
    }

    public void undo(){
        if(undoStack.size()<=1) return;
        undoStack.pop();
        try(ObjectInputStream o=new ObjectInputStream(new ByteArrayInputStream(undoStack.peek()))){
            model=(GameModel)o.readObject();
            if(view!=null) view.setModel(model);
            if(view!=null) view.repaint();
        }catch(Exception e){
            JOptionPane.showMessageDialog(view,"Undo failed: "+e);
        }
    }
}

// ----------------------- GameView -----------------------
class GameView extends JPanel{
    private GameModel model;
    private final GameController controller;

    // TIMER FIELDS
    private int timeLeft = 60;                     // TIMER
    private javax.swing.Timer levelTimer;          // TIMER
    private final JLabel timerLabel = new JLabel("Timer Left:60", SwingConstants.RIGHT);  // TIMER

    private final JLabel statusLabel=new JLabel("",SwingConstants.CENTER);
    private final JButton saveBtn=new JButton("Save");
    private final JButton loadBtn=new JButton("Load");
    private final JButton undoBtn=new JButton("Undo");
    private final JButton menuBtn=new JButton("Menu");
    private final JLabel statusLabel2=new JLabel("",SwingConstants.LEFT);
    private final JButton hintBtn = new JButton("Hint");
    private Integer selectedIdx=null;
    private Integer hintIdx=null;

    private final List<ConfettiParticle> confetti=new ArrayList<>();
    private javax.swing.Timer confettiTimer, advanceTimer;
    private boolean celebrating=false;
    private void attachClickSound(JButton btn) {
        // Attach click sound once
        btn.addActionListener(e -> SoundPlayer.playSound("/sound/button_click.wav", 20f));
    }

    GameView(GameModel model,GameController controller){
        this.model=model;
        this.controller=controller;
        setLayout(null);
        setBackground(new Color(230,220,245));

        statusLabel.setFont(new Font("Segoe UI",Font.BOLD,18));
        add(statusLabel);

        // TIMER LABEL UI
        timerLabel.setFont(new Font("Segoe UI",Font.BOLD,20));        // TIMER
        timerLabel.setForeground(Color.WHITE);                        // TIMER
        add(timerLabel);                                              // TIMER

        saveBtn.addActionListener(e->{
            try{ controller.saveGame();
                JOptionPane.showMessageDialog(this,"Saved!");
            }catch(Exception ex){
                JOptionPane.showMessageDialog(this,"Save failed: "+ex);
            }
        });
        add(saveBtn);

        loadBtn.addActionListener(e->{
            try{ controller.loadGame(); }
            catch(Exception ex){ JOptionPane.showMessageDialog(this,"Load failed: "+ex); }
        });
        add(loadBtn);

        undoBtn.addActionListener(e->controller.undo());
        add(undoBtn);

        menuBtn.addActionListener(e->cards.show(root,"menu"));
        add(menuBtn);
        hintBtn.addActionListener(e -> onHintClicked());
        hintBtn.addActionListener(e -> {
        });
        hintBtn.setText("Hint (" + model.getHintsLeft() + ")");
        add(hintBtn);
        attachClickSound(saveBtn);
        attachClickSound(undoBtn);
        attachClickSound(menuBtn);
        attachClickSound(hintBtn);
        attachClickSound(loadBtn);

        addMouseListener(new MouseAdapter(){
            @Override public void mousePressed(MouseEvent e){
                Point p=e.getPoint();
                List<TubeVisual> tv=computeTubeVisuals();
                for(int i=0;i<tv.size();i++){
                    if(tv.get(i).rect.contains(p)){
                        onTubeClicked(i);
                        return;
                    }
                }
            }
        });

        addComponentListener(new ComponentAdapter(){
            @Override public void componentResized(ComponentEvent e){
                layoutControls();
                repaint();
            }
        });

        layoutControls();
    }

    public void setModel(GameModel m) {
        this.model = m;
        hintIdx = null;
        hintBtn.setText("Hint (" + model.getHintsLeft() + ")");   // <-- FIX
    }


    private void onTubeClicked(int index){
        if(celebrating) return;

        if(selectedIdx==null){
            if(model.getTubes().get(index).isEmpty()){
                statusLabel.setText("Cannot Take Colour From Empty Tube.");
                return;
            }
            selectedIdx=index;
            statusLabel.setText("Selected tube "+(index+1));
        }
        else{
            if(selectedIdx==index){
                selectedIdx=null;
                statusLabel.setText("Selection clear.");
                repaint();
                return;
            }
            controller.selectAndMaybePour(selectedIdx,index);
            selectedIdx=null;
            hintIdx=null;

            if(model.isCompleted()) triggerCelebration();
        }
        repaint();
    }

    private void layoutControls(){
        int w = getWidth(), h = getHeight();

        // Status label stays same
        statusLabel.setBounds(w/4, 40, w/2, 30);  // moved from y = 8 → y = 40


        // ---------- LEFT ----------
        menuBtn.setBounds(12, 8, 80, 32);
        hintBtn.setBounds(100, 8, 80, 32); // moved left side

        // ---------- CENTER (Save, Load, Undo) ----------
        int btnW = 80, btnH = 32;
        int totalWidth = btnW * 3 + 20 * 2;  // 3 buttons, spacing 20px

        int startX = w/2 - totalWidth/2;  // center start

        saveBtn.setBounds(startX, 8, btnW, btnH);
        loadBtn.setBounds(startX + btnW + 20, 8, btnW, btnH);
        undoBtn.setBounds(startX + (btnW + 20) * 2, 8, btnW, btnH);

        // ---------- RIGHT (Timer) ----------
        timerLabel.setBounds(w - 140, 8, 130, 32);  // wide enough for "Timer left:60"
    }

    private void onHintClicked() {
        // No hints left
        if (model.getHintsLeft() <= 0) {
            statusLabel.setText("No hints left!");
            hintBtn.setText("Hint (0)");
            return;
        }

        List<TubeState> tubes = model.getTubes();

        // 1) Try matching same top colours first
        for (int i = 0; i < tubes.size(); i++) {
            TubeState A = tubes.get(i);

            if (A.isEmpty()) continue;

            Color topA = A.peek();

            for (int j = 0; j < tubes.size(); j++) {
                if (i == j) continue;

                TubeState B = tubes.get(j);

                if (B.isFull()) continue;

                // if same top color OR B is empty
                if ((!B.isEmpty() && topA.equals(B.peek())) || B.isEmpty()) {

                    // Perform ONE pour manually
                    A.pop();        // remove one color from A
                    B.push(topA);   // add to B

                    model.useHint();
                    hintBtn.setText("Hint (" + model.getHintsLeft() + ")");

                    statusLabel.setText(
                            "moved colour from tube " + (i + 1) + " → " + (j + 1)
                    );

                    repaint();
                    return;
                }
            }
        }

        statusLabel.setText("No valid hint moves found!");
    }


    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);

        Color left=new Color(150,120,190);
        Color right=new Color(230,210,245);
        g2.setPaint(new GradientPaint(0,0,left,getWidth(),getHeight(),right));
        g2.fillRect(0,0,getWidth(),getHeight());

        if(model==null) return;

        List<TubeVisual> v=computeTubeVisuals();
        for(int i=0;i<v.size();i++){
            drawTube(g2,v.get(i), selectedIdx!=null && selectedIdx==i || hintIdx!=null && hintIdx==i);
        }

        if(celebrating) drawConfetti(g2);

        if(model.isCompleted() && !celebrating) triggerCelebration();
    }

    // ---------------- TIMER ----------------
    public void startLevelTimer(){
        if(levelTimer!=null) levelTimer.stop();
        timeLeft=60;
        timerLabel.setText("Timer left:"+timeLeft);
        levelTimer=new javax.swing.Timer(1000,e->{
            timeLeft--;
            timerLabel.setText("Timer left:"+timeLeft);
            if(timeLeft<=0){
                levelTimer.stop();
                JOptionPane.showMessageDialog(this,"Time up! Level restarting.");
                controller.startNewGame();
            }
        });
        levelTimer.start();
    }

    // ---------------- Confetti ----------------
    private void triggerCelebration(){
        celebrating = true;
        confetti.clear();
        for(int i = 0; i < 120; i++){
            confetti.add(new ConfettiParticle(getWidth(), getHeight()));
        }

        // Confetti animation timer
        confettiTimer = new javax.swing.Timer(33, e -> {
            for(ConfettiParticle p : confetti) p.update(getHeight());
            repaint();
        });
        confettiTimer.start();

        // Show popup immediately
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this,
                    "Well done! Level " + model.getLevel() + " completed!",
                    "Level Complete",
                    JOptionPane.INFORMATION_MESSAGE);
        });

        // Advance to next level after 2.5 seconds
        advanceTimer = new javax.swing.Timer(2500, e -> {
            confettiTimer.stop();
            celebrating = false;
            controller.nextLevel();
        });
        advanceTimer.setRepeats(false);
        advanceTimer.start();
        SoundPlayer.playSound("/sound/win.wav",10f);

    }

    private void drawConfetti(Graphics2D g2){
        for(ConfettiParticle p:confetti){
            g2.setColor(p.color);
            g2.fillRect((int)p.x,(int)p.y,4,4);
        }
    }

    // ---------------- Tube Visual ----------------
    private List<TubeVisual> computeTubeVisuals(){
        int n=model.getTubes().size();
        int tubeW=Math.min(100,(getWidth()-80)/n);
        int tubeH=(int)(tubeW*4.5);
        int spacing=(getWidth()-n*tubeW)/(n+1);
        int x=spacing, y=getHeight()-tubeH-40;
        List<TubeVisual> list=new ArrayList<>();
        for(TubeState t:model.getTubes()){
            list.add(new TubeVisual(new Rectangle(x,y,tubeW,tubeH), t));
            x+=tubeW+spacing;
        }
        return list;
    }

    private void drawTube(Graphics2D g2, TubeVisual tv, boolean highlighted) {

        TubeState tube = tv.tube;
        Rectangle rect = tv.rect;

        int x = rect.x;
        int y = rect.y;
        int w = rect.width;
        int h = rect.height;
        int capacity = tube.getCapacity();
        List<Color> elems = tube.getElements();

        // SHADOW
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillRoundRect(x + 8, y + h - 10, w - 10, 14, 20, 10);

        // OUTER GLASS BODY
        RoundRectangle2D outer =
                new RoundRectangle2D.Double(x, y, w, h, w / 4.0, w / 4.0);
        GradientPaint glassGradient =
                new GradientPaint(x, y, new Color(255, 255, 255, 160),
                        x, y + h, new Color(220, 220, 230, 120));
        g2.setPaint(glassGradient);
        g2.fill(outer);

        g2.setColor(new Color(200, 200, 210, 120));
        g2.setStroke(new BasicStroke(3f));
        g2.draw(outer);

        // TOP RIM
        int rimH = 18;
        RoundRectangle2D rim =
                new RoundRectangle2D.Double(x - 2, y - 6, w + 4, rimH, 18, 18);
        GradientPaint rimGrad =
                new GradientPaint(x, y - 6, new Color(130, 220, 230),
                        x, y + rimH, new Color(80, 180, 200));
        g2.setPaint(rimGrad);
        g2.fill(rim);
        g2.setColor(new Color(255, 255, 255, 180));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(rim);

        // INNER GLASS
        int inset = 10;
        int innerX = x + inset;
        int innerW = w - inset * 2;
        int innerY = y + rimH / 2 + 6;
        int innerH = h - rimH / 2 - 12;

        RoundRectangle2D innerGlass =
                new RoundRectangle2D.Double(innerX, innerY, innerW, innerH,
                        innerW / 6.0, innerW / 6.0);

        g2.setColor(new Color(255, 255, 255, 40));
        g2.fill(innerGlass);

        // LIQUID SLOTS
        int availableH = innerH - 10;
        int layerH = availableH / capacity;
        int liquidLeft = innerX + 6;
        int liquidWidth = innerW - 12;
        int baseY = innerY + innerH - 6;

        g2.setColor(new Color(255, 255, 255, 30));
        for (int i = 0; i < capacity; i++) {
            int ySlot = baseY - (i + 1) * layerH;
            RoundRectangle2D slot =
                    new RoundRectangle2D.Double(liquidLeft, ySlot,
                            liquidWidth, layerH - 6, 8, 8);
            g2.fill(slot);
        }

        // LIQUID COLORS
        for (int i = 0; i < elems.size(); i++) {
            Color col = elems.get(i);
            int ySlot = baseY - (i + 1) * layerH;

            Shape liquidShape =
                    new RoundRectangle2D.Double(liquidLeft, ySlot,
                            liquidWidth, layerH - 6, 8, 8);

            Color darker = col.darker();
            GradientPaint liquidGrad =
                    new GradientPaint(liquidLeft, ySlot, col,
                            liquidLeft, ySlot + layerH, darker);
            g2.setPaint(liquidGrad);
            g2.fill(liquidShape);

            // TOP LIQUID GLOSS
            if (i == elems.size() - 1) {
                int glossH = Math.max(6, layerH / 3);
                RoundRectangle2D gloss =
                        new RoundRectangle2D.Double(liquidLeft + 4, ySlot + 2,
                                liquidWidth - 8, glossH, glossH, glossH);
                g2.setColor(new Color(255, 255, 255, 90));
                g2.fill(gloss);
            }

            g2.setColor(new Color(0, 0, 0, 60));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(liquidShape);
        }

        // GLASS HIGHLIGHT
        GradientPaint ref =
                new GradientPaint(x + w * 0.15f, y, new Color(255, 255, 255, 150),
                        x + w * 0.35f, y + h, new Color(255, 255, 255, 10));
        g2.setPaint(ref);

        GeneralPath highlight = new GeneralPath();
        float hx = x + w * 0.12f;
        highlight.moveTo(hx, y + 8);
        highlight.curveTo(hx + 6, y + h * 0.45f,
                hx + 4, y + h * 0.6f, hx, y + h - 6);
        highlight.lineTo(hx + 10, y + h - 6);
        highlight.curveTo(hx + 12, y + h * 0.6f,
                hx + 14, y + h * 0.45f, hx + 8, y + 8);
        highlight.closePath();
        g2.fill(highlight);

        // GLINT
        Ellipse2D glint =
                new Ellipse2D.Double(x + w * 0.62, y - 4, w * 0.14, 8);
        g2.setColor(new Color(255, 255, 255, 180));
        g2.fill(glint);

        // INDEX LABEL
        g2.setColor(new Color(0, 0, 0, 120));
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g2.drawString(String.valueOf(tube.getIndex() + 1),
                x + w / 2 - 4, y + h + 18);

        // HIGHLIGHT GLOW
        if (highlighted) {
            g2.setColor(new Color(255, 255, 255, 40));
            g2.setStroke(new BasicStroke(4f));
            RoundRectangle2D glow =
                    new RoundRectangle2D.Double(x - 4, y - 4,
                            w + 8, h + 8, w / 4.0 + 4, w / 4.0 + 4);
            g2.draw(glow);
        }
    }
    private class TubeVisual {
        public TubeState tube;
        Rectangle rect;

        TubeVisual(Rectangle r, TubeState s) {
            this.rect = r;
            this.tube = s;
        }
    }

    private class ConfettiParticle{
        double x,y,vy;
        Color color;
        ConfettiParticle(int w,int h){
            Random r=new Random();
            x=r.nextInt(w); y=r.nextInt(h/2);
            vy=2+r.nextDouble()*3;
            color=new Color(r.nextInt(256),r.nextInt(256),r.nextInt(256));
        }
        void update(int h){
            y+=vy;
            if(y>h) y=0;
        }
    }
}
}






