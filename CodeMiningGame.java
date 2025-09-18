// CodeMiningGame.java
import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.Point;
import java.sql.*;
import java.util.*;
import java.util.List;

/**
 * CodeMiningGame - emoji-only animated game.
 * Constructor: CodeMiningGame(String username, int rows, int cols, String levelName, String themeName)
 *
 * Places traps (~1/4 cells), bananas, one treasure. Player has 3 lives.
 * Clicking a tile reveals immediately. Trap -> lose life. Banana -> gain life.
 * Rocks prompt a random question to earn score and occasional shield/power-up.
 * Fully animated with emoji rain, tile animations, monkey hop, theme switcher and leaderboard.
 */
public class CodeMiningGame extends JFrame {
    private final int rows, cols;
    private final String username;
    private final String levelName;
    private String themeName;

    private final JButton[][] cells;
    private final CellType[][] hidden;
    private final boolean[][] revealed;
    private int monkeyR = 0, monkeyC = 0;

    // Lives & game
    private int lives = 3;               // starts with 3 lives as requested
    private int score = 0;
    private boolean shield = false;      // shield power-up (one-time)
    private boolean hintAvailable = true;

    // UI
    private final JLabel lblLives = new JLabel();
    private final JLabel lblScore = new JLabel();
    private final JProgressBar progressBar = new JProgressBar();
    private final JLabel questionLabel = new JLabel("", SwingConstants.CENTER);
    private final JComboBox<String> answerDrop = new JComboBox<>();
    private final JButton submitBtn = new JButton("✅ Answer");
    private final JProgressBar questionTimerBar = new JProgressBar();

    // Question pool
    private final List<String[]> questionPool = new ArrayList<>();
    private String currentCorrect = null;
    private JButton lastClicked = null;

    // Leaderboard
    private final DefaultListModel<String> lbModel = new DefaultListModel<>();

    // Timer
    private javax.swing.Timer questionTimer;

    private final Random rand = new Random();

    private enum CellType { ROCK, BANANA, TRAP, TREASURE }

    // Constructor
    public CodeMiningGame(String username, int rows, int cols, String levelName, String themeName) {
        super("⛏️ Code Mining — " + username + " (" + levelName + ")");
        this.username = username;
        this.rows = Math.max(4, rows);
        this.cols = Math.max(4, cols);
        this.levelName = levelName == null ? "Medium" : levelName;
        this.themeName = themeName == null ? "Colorful" : themeName;

        // lives by difficulty tweak (optional)
        if ("Easy".equals(this.levelName)) lives = 4;
        else if ("Hard".equals(this.levelName)) lives = 3;
        else lives = 3;

        cells = new JButton[this.rows][this.cols];
        hidden = new CellType[this.rows][this.cols];
        revealed = new boolean[this.rows][this.cols];

        buildQuestionPool();
        buildUI();
        generateHiddenGrid();    // places traps (1/4), bananas, treasure
        loadLeaderboardFromDB();

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // Build UI
    private void buildUI() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8,8));

        // Top status: lives and score
        JPanel top = new JPanel(new GridLayout(1,3,6,6));
        lblLives.setFont(new Font("Segoe UI Emoji", Font.BOLD, 16));
        lblScore.setFont(new Font("Segoe UI Emoji", Font.BOLD, 16));
        updateStatusLabels();
        top.add(lblLives);
        top.add(lblScore);

        progressBar.setMinimum(0);
        progressBar.setMaximum(rows * cols);
        progressBar.setValue(0);
        progressBar.setStringPainted(true);
        top.add(progressBar);
        add(top, BorderLayout.NORTH);

        // Center grid
        JPanel grid = new JPanel(new GridLayout(rows, cols, 6, 6));
        int preferred = Math.max(56, 520 / Math.max(rows, cols));
        for (int r=0;r<rows;r++){
            for (int c=0;c<cols;c++){
                JButton b = new JButton("🪨");
                b.setFont(new Font("Segoe UI Emoji", Font.PLAIN, Math.max(20, preferred/2)));
                b.setPreferredSize(new Dimension(preferred, preferred));
                b.setOpaque(true);
                b.setBackground(randomBlockColor());
                b.setBorder(new LineBorder(new Color(120,80,50), 2, true));
                final int rr = r, cc = c;
                b.addActionListener(e -> handleCellSelect(rr, cc, b));
                cells[r][c] = b;
                grid.add(b);
            }
        }
        add(new JScrollPane(grid), BorderLayout.CENTER);

        // Right: leaderboard
        JPanel right = new JPanel(new BorderLayout(6,6));
        right.setPreferredSize(new Dimension(220, Math.max(240, rows * 30)));
        JLabel lbTitle = new JLabel("🏆 Leaderboard", SwingConstants.CENTER);
        lbTitle.setFont(new Font("Segoe UI Emoji", Font.BOLD, 14));
        right.add(lbTitle, BorderLayout.NORTH);
        JList<String> lbList = new JList<>(lbModel);
        lbList.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
        right.add(new JScrollPane(lbList), BorderLayout.CENTER);
        add(right, BorderLayout.EAST);

        // Bottom: question area
        JPanel bottom = new JPanel(new BorderLayout(6,6));
        questionLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        bottom.add(questionLabel, BorderLayout.NORTH);

        JPanel answerRow = new JPanel(new BorderLayout(8,8));
        answerDrop.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        answerRow.add(answerDrop, BorderLayout.CENTER);
        submitBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        answerRow.add(submitBtn, BorderLayout.EAST);
        bottom.add(answerRow, BorderLayout.CENTER);

        questionTimerBar.setPreferredSize(new Dimension(200, 14));
        bottom.add(questionTimerBar, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);

        // Left controls
        JPanel left = new JPanel(new GridLayout(4,1,8,8));
        JButton hintBtn = new JButton("🔎 Hint");
        JButton themeBtn = new JButton("🎨 Theme");
        JButton showLB = new JButton("📜 Scores");
        JButton quitBtn = new JButton("🚪 Quit");
        left.add(hintBtn); left.add(themeBtn); left.add(showLB); left.add(quitBtn);
        add(left, BorderLayout.WEST);

        // Handlers
        submitBtn.addActionListener(e -> submitAnswer());
        hintBtn.addActionListener(e -> useHint());
        themeBtn.addActionListener(e -> cycleTheme());
        showLB.addActionListener(e -> showLeaderboardDialog());
        quitBtn.addActionListener(e -> { saveScoreToDB(); dispose(); });

        // initial monkey highlight
        highlightMonkey(monkeyR, monkeyC);
        pickRandomQuestion(); // prepare question for later
        applyTheme(themeName);
    }

    private Color randomBlockColor() {
        float h = rand.nextFloat();
        float s = 0.25f + rand.nextFloat()*0.45f;
        float b = 0.75f + rand.nextFloat()*0.2f;
        return Color.getHSBColor(h,s,b);
    }

    // Questions
    private void buildQuestionPool() {
        questionPool.clear();
        questionPool.add(new String[]{"Which keyword is used to inherit a class in Java?", "super","this","extends","implements","extends"});
        questionPool.add(new String[]{"What is JVM?", "Java Virtual Machine","Java Verified Module","Java Visual Machine","Java View Model","Java Virtual Machine"});
        questionPool.add(new String[]{"Which collection disallows duplicates?", "List","Set","Map","Queue","Set"});
        questionPool.add(new String[]{"Which loop runs at least once?", "for","while","do-while","foreach","do-while"});
        questionPool.add(new String[]{"What does System.out.println(2+\"2\") print?", "22","4","Error","2 2","22"});
        questionPool.add(new String[]{"Which exception for divide by zero?", "NullPointerException","ArithmeticException","IndexOutOfBounds","IOException","ArithmeticException"});
        questionPool.add(new String[]{"Which JDBC class prepares parameterized SQL?", "Statement","PreparedStatement","ResultSet","DriverManager","PreparedStatement"});
        questionPool.add(new String[]{"Which method signature is entry point?", "public static void main(String[] args)","public void main()","static void start()","void run()","public static void main(String[] args)"});
        // Add more if desired
    }

    // Grid generation: traps ~ 1/4 of cells
    private void generateHiddenGrid() {
        for (int r=0;r<rows;r++) for (int c=0;c<cols;c++) { hidden[r][c] = CellType.ROCK; revealed[r][c] = false; }

        // treasure (not at starting 0,0)
        int tr, tc;
        do { tr = rand.nextInt(rows); tc = rand.nextInt(cols); } while (tr==0 && tc==0);
        hidden[tr][tc] = CellType.TREASURE;

        // traps ~ 1/4
        int trapCount = Math.max(1, (rows * cols) / 4);
        for (int i=0;i<trapCount;i++){
            int r,c;
            do { r = rand.nextInt(rows); c = rand.nextInt(cols); } while (hidden[r][c] != CellType.ROCK || (r==0 && c==0));
            hidden[r][c] = CellType.TRAP;
        }

        // bananas ~ 1/8
        int bananaCount = Math.max(1, (rows * cols) / 8);
        for (int i=0;i<bananaCount;i++){
            int r,c;
            do { r = rand.nextInt(rows); c = rand.nextInt(cols); } while (hidden[r][c] != CellType.ROCK || (r==0 && c==0));
            hidden[r][c] = CellType.BANANA;
        }

        progressBar.setValue(0);
        progressBar.setMaximum(rows * cols);
    }

    // Handle selecting a cell (reveals immediately)
    private void handleCellSelect(int r, int c, JButton btn) {
        if (revealed[r][c]) { flashMessage("This rock is already uncovered."); return; }
        if (Math.abs(r - monkeyR) + Math.abs(c - monkeyC) != 1) { flashMessage("Move to an adjacent block only."); return; }

        // Reveal immediately
        revealed[r][c] = true;
        lastClicked = btn;
        lastClicked.putClientProperty("r", r);
        lastClicked.putClientProperty("c", c);

        // animate tile tap
        animateTileTap(btn);

        // move monkey to tile (animated) then apply effect
        animateMonkeyTo(r, c, () -> applyCellEffect(r, c, btn));
    }

    private void animateTileTap(JButton b) {
        final Point orig = b.getLocation();
        final int steps = 6;
        final int delay = 30;
        final javax.swing.Timer t = new javax.swing.Timer(delay, null);
        final int[] i = {0};
        t.addActionListener(e -> {
            int dx = (i[0] % 2 == 0) ? -6 : 6;
            // move via setLocation is unsafe in layout-managed container; instead use border flash
            if (i[0] % 2 == 0) b.setBorder(new LineBorder(Color.WHITE, 4, true));
            else b.setBorder(new LineBorder(new Color(200,80,80), 4, true));
            if (++i[0] > steps) {
                t.stop();
                b.setBorder(new LineBorder(new Color(120,80,50), 2, true));
            }
        });
        t.start();
    }

    // Apply effect after moving
    private void applyCellEffect(int r, int c, JButton b) {
        CellType t = hidden[r][c];
        switch (t) {
            case ROCK:
                b.setText("⬜");
                b.setBackground(Color.WHITE);
                // Ask question to earn score / chance for power-up
                askQuestionForTile();
                break;
            case BANANA:
                b.setText("🍌");
                b.setBackground(new Color(255,240,145));
                if (lives < 5) {
                    lives++;
                    flashMessage("🍌 Banana! You gained a life. Lives: " + lives);
                } else {
                    flashMessage("🍌 Banana! (Lives are already max)");
                }
                score += 8;
                progressBar.setValue(progressBar.getValue() + 1);
                updateStatusLabels();
                break;
            case TRAP:
                // if shield active, consume shield instead of life
                if (shield) {
                    shield = false;
                    b.setText("🛡️");
                    b.setBackground(new Color(200,230,255));
                    flashMessage("🛡️ Shield saved you from a trap!");
                } else {
                    b.setText("💀");
                    b.setBackground(new Color(230,90,90));
                    lives--;
                    playTrapEffects();
                    updateStatusLabels();
                    if (lives <= 0) {
                        flashMessage("💥 You lost your last life. Game Over.");
                        saveScoreAndExit();
                        return;
                    }
                }
                progressBar.setValue(progressBar.getValue() + 1);
                break;
            case TREASURE:
                b.setText("💎");
                b.setBackground(new Color(160,240,240));
                score += 150;
                emojiRain(new String[]{"🎉","💎","🏆"});
                flashMessage("🎊 Treasure found! You win! Score +" + 150);
                saveScoreAndExit();
                return;
        }
    }

    // Ask question for ROCK tiles only
    private void askQuestionForTile() {
        pickRandomQuestion();
        startQuestionTimer(levelName);
    }

    private void pickRandomQuestion() {
        Collections.shuffle(questionPool);
        String[] q = questionPool.get(0);
        questionLabel.setText("<html><div style='text-align:center;'>❓ " + q[0] + "</div></html>");
        List<String> opts = Arrays.asList(q[1], q[2], q[3], q[4]);
        Collections.shuffle(opts);
        answerDrop.removeAllItems();
        for (String o : opts) answerDrop.addItem(o);
        currentCorrect = q[5];
    }

    private void startQuestionTimer(String level) {
        int seconds = switch(level) {
            case "Easy" -> 20;
            case "Medium" -> 15;
            case "Hard" -> 10;
            default -> 15;
        };
        if (questionTimer != null && questionTimer.isRunning()) questionTimer.stop();
        questionTimerBar.setMaximum(seconds*10);
        questionTimerBar.setValue(seconds*10);
        final int[] ticks = {seconds*10};
        questionTimer = new javax.swing.Timer(100, null);
        questionTimer.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ticks[0]--;
                questionTimerBar.setValue(ticks[0]);
                float pct = (float) ticks[0] / (seconds*10);
                if (pct > 0.6f) questionTimerBar.setForeground(new Color(60,180,75));
                else if (pct > 0.25f) questionTimerBar.setForeground(new Color(255,180,40));
                else questionTimerBar.setForeground(new Color(230,80,60));
                if (ticks[0] <= 0) {
                    questionTimer.stop();
                    flashMessage("⏱️ Time's up — counted as wrong.");
                    evaluateAnswer(null);
                }
            }
        });
        questionTimer.start();
    }

    // Submit answer
    private void submitAnswer() {
        if (currentCorrect == null) { flashMessage("No question active."); return; }
        String sel = (String) answerDrop.getSelectedItem();
        evaluateAnswer(sel);
    }

    // Evaluate answer effect
    private void evaluateAnswer(String selected) {
        if (questionTimer != null && questionTimer.isRunning()) questionTimer.stop();
        boolean correct = selected != null && selected.equals(currentCorrect);
        if (correct) {
            score += 10;
            flashMessage("✅ Correct! +10 score");
            emojiRain(new String[]{"✨","🎉"});
            // chance to get a shield power-up
            if (rand.nextInt(100) < 12) { shield = true; flashMessage("🛡️ You found a shield power-up!"); }
        } else {
            score = Math.max(0, score - 3);
            flashMessage("❌ Wrong! -3 score");
            emojiRain(new String[]{"💀","🔥"});
        }
        updateStatusLabels();
        progressBar.setValue(progressBar.getValue() + 1);

        // if lastClicked exists and was rock, we already revealed it (so nothing more to do)
        currentCorrect = null;
    }

    // Animate monkey movement step-by-step to tile (then run callback)
    private void animateMonkeyTo(int tr, int tc, Runnable callback) {
        // clear previous monkey mark
        if ("🐵".equals(cells[monkeyR][monkeyC].getText())) {
            cells[monkeyR][monkeyC].setText("⬜");
            cells[monkeyR][monkeyC].setBackground(Color.WHITE);
        }

        java.util.List<Point> path = computePath(monkeyR, monkeyC, tr, tc);
        final int[] idx = {0};
        javax.swing.Timer t = new javax.swing.Timer(160, null);
        t.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (idx[0] >= path.size()) {
                    ((javax.swing.Timer) e.getSource()).stop();
                    monkeyR = tr; monkeyC = tc;
                    highlightMonkey(monkeyR, monkeyC);
                    if (callback != null) callback.run();
                    return;
                }
                Point p = path.get(idx[0]++);
                // clear any previous monkey emoji
                for (int r=0;r<rows;r++) for (int c=0;c<cols;c++) if ("🐵".equals(cells[r][c].getText())) cells[r][c].setText("⬜");
                monkeyR = p.x; monkeyC = p.y;
                cells[monkeyR][monkeyC].setText("🐵");
                cells[monkeyR][monkeyC].setBackground(new Color(255,223,88));
                // small bounce: briefly enlarge font then revert (animation-like)
                final JButton b = cells[monkeyR][monkeyC];
                final int origSize = b.getFont().getSize();
                b.setFont(b.getFont().deriveFont((float)(origSize + 6)));
                javax.swing.Timer small = new javax.swing.Timer(120, ev -> b.setFont(b.getFont().deriveFont((float)origSize)));
                small.setRepeats(false); small.start();
            }
        });
        t.start();
    }

    private java.util.List<Point> computePath(int sr, int sc, int tr, int tc) {
        java.util.List<Point> p = new ArrayList<>();
        int cr = sr, cc = sc;
        while (cr != tr || cc != tc) {
            if (cr < tr) cr++;
            else if (cr > tr) cr--;
            else if (cc < tc) cc++;
            else if (cc > tc) cc--;
            p.add(new Point(cr, cc));
        }
        return p;
    }

    private void highlightMonkey(int r, int c) {
        for (int rr=0; rr<rows; rr++) for (int cc=0; cc<cols; cc++) cells[rr][cc].setBorder(new LineBorder(new Color(120,80,50), 2, true));
        JButton b = cells[r][c];
        b.setBorder(new LineBorder(new Color(255,200,0), 4, true));
        b.setText("🐵");
        b.setBackground(new Color(255,223,88));
    }

    // Visuals: emoji rain
    private void emojiRain(String[] emojis) {
        JLayeredPane layered = getLayeredPane();
        int count = Math.min(18, rows * cols / 2 + 6);
        for (int i=0;i<count;i++){
            JLabel lbl = new JLabel(emojis[rand.nextInt(emojis.length)]);
            lbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
            int x = rand.nextInt(Math.max(50, getWidth() - 80));
            lbl.setBounds(x, -30 - rand.nextInt(200), 40, 40);
            layered.add(lbl, JLayeredPane.POPUP_LAYER);
            new Thread(() -> {
                try {
                    int y = lbl.getY();
                    while (y < getHeight() + 30) {
                        y += 10 + rand.nextInt(14);
                        final int yy = y;
                        SwingUtilities.invokeLater(() -> lbl.setLocation(lbl.getX(), yy));
                        Thread.sleep(35 + rand.nextInt(40));
                    }
                    SwingUtilities.invokeLater(() -> layered.remove(lbl));
                } catch (InterruptedException ignored) {}
            }).start();
        }
    }

    private void playTrapEffects() {
        emojiRain(new String[] {"💀","⚡"});
        // window shake — use final variables for lambda capture
        final Point orig = getLocation();
        final int origX = orig.x, origY = orig.y;
        final int shake = 8;
        new Thread(() -> {
            try {
                for (int i=0;i<10;i++) {
                    final int dx = (i % 2 == 0) ? shake : -shake;
                    final int dy = (i % 2 == 0) ? -shake/2 : shake/2;
                    SwingUtilities.invokeLater(() -> setLocation(origX + dx, origY + dy));
                    Thread.sleep(30);
                }
                SwingUtilities.invokeLater(() -> setLocation(origX, origY));
            } catch (InterruptedException ignored) {}
        }).start();
    }

    // Small message popup
    private void flashMessage(String msg) {
        // simple JOptionPane for reliability
        JOptionPane.showMessageDialog(this, msg);
    }

    // Hint usage
    private void useHint() {
        if (!hintAvailable) { flashMessage("🔎 Hint already used."); return; }
        hintAvailable = false;
        if (currentCorrect != null && !currentCorrect.isEmpty()) {
            flashMessage("🔎 Hint: correct option starts with '" + currentCorrect.charAt(0) + "'");
        } else {
            flashMessage("🔎 Hint: Use it when a question appears!");
        }
        updateStatusLabels();
    }

    private void cycleTheme() {
        if ("Colorful".equals(themeName)) themeName = "Light";
        else if ("Light".equals(themeName)) themeName = "Dark";
        else themeName = "Colorful";
        applyTheme(themeName);
    }

    private void applyTheme(String t) {
        this.themeName = t;
        Color bg = Color.WHITE;
        if ("Dark".equals(t)) bg = new Color(24,24,28);
        else if ("Colorful".equals(t)) bg = new Color(250,245,255);
        getContentPane().setBackground(bg);
        questionLabel.setForeground(t.equals("Dark") ? Color.WHITE : Color.DARK_GRAY);
        lblLives.setForeground(t.equals("Dark") ? Color.GREEN : Color.DARK_GRAY);
    }

    // Update lives/score text
    private void updateStatusLabels() {
        lblLives.setText("❤️ Lives: " + lives + (shield ? "  🛡" : ""));
        lblScore.setText("🏆 Score: " + score + (hintAvailable ? "  🔎" : ""));
    }

    // DB leaderboard
    private void loadLeaderboardFromDB() {
        lbModel.clear();
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement ps = conn.prepareStatement("SELECT username,score,level,played_at FROM leaderboard ORDER BY score DESC LIMIT 10");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lbModel.addElement(String.format("🏅 %s — %d pts (%s)", rs.getString("username"), rs.getInt("score"), rs.getString("level")));
            }
        } catch (SQLException ex) {
            lbModel.addElement("⚠️ Leaderboard unavailable");
            // don't crash; printed for debugging
            ex.printStackTrace();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void saveScoreToDB() {
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement ps = conn.prepareStatement("INSERT INTO leaderboard(username,score,level) VALUES(?,?,?)");
            ps.setString(1, username);
            ps.setInt(2, score);
            ps.setString(3, levelName);
            ps.executeUpdate();
        } catch (SQLException ex) {
            ex.printStackTrace();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void saveScoreAndExit() {
        saveScoreToDB();
        loadLeaderboardFromDB();
        JOptionPane.showMessageDialog(this, new JScrollPane(new JList<>(lbModel)), "Leaderboard (Top)", JOptionPane.PLAIN_MESSAGE);
        dispose();
    }

    private void showLeaderboardDialog() {
        loadLeaderboardFromDB();
        JList<String> list = new JList<>(lbModel);
        list.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
        JScrollPane sp = new JScrollPane(list);
        sp.setPreferredSize(new Dimension(420, 320));
        JOptionPane.showMessageDialog(this, sp, "Leaderboard — Top Players", JOptionPane.PLAIN_MESSAGE);
    }
}
