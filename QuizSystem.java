import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sri Sankara Arts and Science College - Quiz Competition (Java Swing)
 * Flow  : Login -> Home (Start Quiz) -> Timed quiz (click Next) -> Result saved
 * Admin : Login as admin -> ranked list of all students' marks
 * Default admin -> username: admin   password: admin123
 * Files created automatically: users.txt, results.txt
 */
public class QuizSystem extends JFrame {

    static final String COLLEGE = "Sri Sankara Arts and Science College";
    static final String USERS_FILE = "users.txt";
    static final String RESULTS_FILE = "results.txt";
    static final int TIME_PER_QUESTION = 30; // seconds

    // ---------- Colors ----------
    static final Color NAVY = new Color(27, 42, 92);
    static final Color BLUE = new Color(46, 79, 163);
    static final Color GOLD = new Color(245, 179, 53);
    static final Color GREEN = new Color(46, 158, 91);
    static final Color RED = new Color(214, 69, 69);
    static final Color ORANGE = new Color(240, 140, 40);
    static final Color GRAY = new Color(110, 118, 140);
    static final Color BG = new Color(238, 242, 250);

    static class Question {
        final String text;
        final int correct;
        final String[] options;

        Question(String text, int correct, String... options) {
            this.text = text;
            this.correct = correct;
            this.options = options;
        }
    }

    // ---------- Custom look components ----------
    static class GradientPanel extends JPanel {
        private final Color c1, c2;

        GradientPanel(Color c1, Color c2) {
            this.c1 = c1;
            this.c2 = c2;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    static class Card extends JPanel {
        Card() { setOpaque(false); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            g2.dispose();
        }
    }

    static class RoundButton extends JButton {
        private final Color base;
        private boolean hover;

        RoundButton(String text, Color base) {
            super(text);
            this.base = base;
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 16));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 26, 10, 26));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hover ? base.brighter() : base);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(color);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private static void styleField(JTextField f) {
        f.setFont(new Font("SansSerif", Font.PLAIN, 15));
        f.setBorder(new CompoundBorder(new LineBorder(new Color(200, 208, 225), 1, true),
                new EmptyBorder(9, 12, 9, 12)));
    }

    // ---------- UI components ----------
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final JTextField tfUser = new JTextField(15);
    private final JPasswordField pfPass = new JPasswordField(15);
    private final JLabel lblWelcome = label("", 26, true, NAVY);
    private final JLabel lblProgress = label("", 15, true, NAVY);
    private final JLabel lblTimer = label("", 20, true, GOLD);
    private final JLabel lblQuestion = label("", 19, true, NAVY);
    private final JLabel lblCount = label("", 15, true, GOLD);
    private final JRadioButton[] radios = new JRadioButton[4];
    private final ButtonGroup group = new ButtonGroup();
    private final JProgressBar bar = new JProgressBar();
    private final RoundButton btnNext = new RoundButton("Next  >", GREEN);
    private DefaultTableModel adminModel;

    // ---------- State ----------
    private final Timer timer = new Timer(1000, e -> tick());
    private List<Question> quiz;
    private String currentUser;
    private int cur, score, timeLeft;

    public QuizSystem() {
        if (findUser("admin") == null) appendLine(USERS_FILE, "admin,admin123,ADMIN");

        setTitle(COLLEGE + " - Quiz Competition");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 600);
        setMinimumSize(new Dimension(820, 560));
        setLocationRelativeTo(null);

        root.add(buildLogin(), "LOGIN");
        root.add(buildHome(), "HOME");
        root.add(buildQuiz(), "QUIZ");
        root.add(buildAdmin(), "ADMIN");
        add(root);
        cards.show(root, "LOGIN");
    }

    // ---------- Questions (add or change your questions here) ----------
    private static List<Question> loadQuestions() {
        List<Question> l = new ArrayList<>();
        l.add(new Question("Which keyword is used to inherit a class in Java?", 1, "implements", "extends", "inherits", "super"));
        l.add(new Question("Which of these is NOT a primitive data type?", 2, "int", "boolean", "String", "char"));
        l.add(new Question("What is the default value of an int instance variable?", 1, "null", "0", "undefined", "-1"));
        l.add(new Question("Which collection does NOT allow duplicate elements?", 3, "ArrayList", "LinkedList", "Vector", "HashSet"));
        l.add(new Question("Which method is the entry point of a Java program?", 2, "start()", "run()", "main()", "init()"));
        l.add(new Question("Which keyword prevents a method from being overridden?", 1, "static", "final", "abstract", "private"));
        l.add(new Question("Which block is used to handle exceptions in Java?", 0, "try-catch", "if-else", "switch", "for-each"));
        l.add(new Question("What does JVM stand for?", 1, "Java Variable Method", "Java Virtual Machine", "Joint Visual Model", "Java Verified Module"));
        l.add(new Question("Which interface is implemented by ArrayList?", 2, "Map", "Set", "List", "Queue"));
        l.add(new Question("Same method name with different parameters is called?", 1, "Overriding", "Overloading", "Encapsulation", "Abstraction"));
        return l;
    }

    // ---------- 1. Login page ----------
    private JPanel buildLogin() {
        JPanel p = new JPanel(new GridLayout(1, 2));

        // Left: college banner
        GradientPanel left = new GradientPanel(NAVY, BLUE);
        left.setLayout(new GridBagLayout());
        left.add(new JLabel("<html><body style='width:330px'><center>"
                + "<font color='#F5B335' size='4'>WELCOME TO</font><br><br>"
                + "<font color='#FFFFFF' size='5'><b>SRI SANKARA ARTS AND SCIENCE COLLEGE</b></font><br><br>"
                + "<font color='#F5B335' size='6'><b>QUIZ COMPETITION</b></font><br><br>"
                + "<font color='#D5DEF5' size='4'>Test your knowledge. Win the title!</font>"
                + "</center></body></html>"));

        // Right: login form
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(5, 50, 5, 50);

        styleField(tfUser);
        styleField(pfPass);
        JLabel title = label("Login", 28, true, NAVY);
        title.setHorizontalAlignment(SwingConstants.LEFT);
        JLabel sub = label("Enter your username and password", 13, false, GRAY);
        sub.setHorizontalAlignment(SwingConstants.LEFT);
        JLabel lu = label("Username", 14, true, NAVY);
        JLabel lp = label("Password", 14, true, NAVY);
        lu.setHorizontalAlignment(SwingConstants.LEFT);
        lp.setHorizontalAlignment(SwingConstants.LEFT);
        RoundButton btnLogin = new RoundButton("Login", BLUE);
        RoundButton btnReg = new RoundButton("Register (New Student)", GOLD);
        btnReg.setForeground(NAVY);

        right.add(title, g);
        right.add(sub, g);
        g.insets = new Insets(18, 50, 3, 50);
        right.add(lu, g);
        g.insets = new Insets(3, 50, 5, 50);
        right.add(tfUser, g);
        g.insets = new Insets(10, 50, 3, 50);
        right.add(lp, g);
        g.insets = new Insets(3, 50, 5, 50);
        right.add(pfPass, g);
        g.insets = new Insets(22, 50, 6, 50);
        right.add(btnLogin, g);
        g.insets = new Insets(5, 50, 5, 50);
        right.add(btnReg, g);

        tfUser.addActionListener(e -> pfPass.requestFocus());
        pfPass.addActionListener(e -> btnLogin.doClick()); // Enter key support

        btnLogin.addActionListener(e -> {
            String u = tfUser.getText().trim();
            String pw = new String(pfPass.getPassword());
            String[] rec = findUser(u);
            if (rec == null || !rec[0].equals(pw)) {
                msg("Invalid username or password!");
                return;
            }
            currentUser = u;
            if (rec[1].equals("ADMIN")) {
                refreshAdminTable();
                cards.show(root, "ADMIN");
            } else {
                lblWelcome.setText("Welcome, " + u + "!");
                cards.show(root, "HOME");
            }
        });

        btnReg.addActionListener(e -> {
            String u = tfUser.getText().trim();
            String pw = new String(pfPass.getPassword());
            if (u.isEmpty() || pw.isEmpty()) { msg("Enter username and password to register."); return; }
            if (u.contains(",") || pw.contains(",")) { msg("Comma (,) is not allowed."); return; }
            if (findUser(u) != null) { msg("Username already exists!"); return; }
            appendLine(USERS_FILE, u + "," + pw + ",STUDENT");
            msg("Registration successful! Now click Login.");
        });

        p.add(left);
        p.add(right);
        return p;
    }

    // ---------- 2. Home page (student) ----------
    private JPanel buildHome() {
        GradientPanel p = new GradientPanel(NAVY, BLUE);
        p.setLayout(new GridBagLayout());

        Card card = new Card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(35, 60, 35, 60));

        JLabel college = label(COLLEGE, 17, true, GRAY);
        JLabel comp = label("QUIZ COMPETITION", 24, true, new Color(200, 135, 10));
        JLabel rules = new JLabel("<html><center>" + loadQuestions().size() + " questions &nbsp;|&nbsp; "
                + TIME_PER_QUESTION + " seconds each<br>"
                + "Select an option and click <b>Next</b> to continue<br>"
                + "Unanswered questions score 0. All the best!</center></html>");
        rules.setFont(new Font("SansSerif", Font.PLAIN, 14));
        rules.setForeground(GRAY);
        rules.setAlignmentX(Component.CENTER_ALIGNMENT);

        RoundButton start = new RoundButton("Start Quiz", GOLD);
        start.setForeground(NAVY);
        start.setFont(new Font("SansSerif", Font.BOLD, 22));
        start.setBorder(new EmptyBorder(14, 60, 14, 60));
        start.setAlignmentX(Component.CENTER_ALIGNMENT);
        RoundButton logout = new RoundButton("Logout", GRAY);
        logout.setAlignmentX(Component.CENTER_ALIGNMENT);

        start.addActionListener(e -> startQuiz());
        logout.addActionListener(e -> logout());

        card.add(college);
        card.add(Box.createVerticalStrut(4));
        card.add(comp);
        card.add(Box.createVerticalStrut(22));
        card.add(lblWelcome);
        card.add(Box.createVerticalStrut(15));
        card.add(rules);
        card.add(Box.createVerticalStrut(28));
        card.add(start);
        card.add(Box.createVerticalStrut(14));
        card.add(logout);
        p.add(card);
        return p;
    }

    // ---------- 3. Quiz page ----------
    private JPanel buildQuiz() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG);

        // header
        GradientPanel head = new GradientPanel(NAVY, BLUE);
        head.setLayout(new BorderLayout());
        head.setBorder(new EmptyBorder(14, 25, 14, 25));
        head.add(label(COLLEGE + "  |  Quiz Competition", 16, true, Color.WHITE), BorderLayout.WEST);
        head.add(lblTimer, BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(18, 30, 18, 30));

        // progress text + time bar
        bar.setMaximum(TIME_PER_QUESTION);
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(100, 12));
        JPanel info = new JPanel(new BorderLayout(0, 6));
        info.setOpaque(false);
        info.add(lblProgress, BorderLayout.NORTH);
        info.add(bar, BorderLayout.SOUTH);
        body.add(info, BorderLayout.NORTH);

        // question card
        Card card = new Card();
        card.setLayout(new BorderLayout(0, 18));
        card.setBorder(new EmptyBorder(22, 28, 22, 28));
        card.add(lblQuestion, BorderLayout.NORTH);

        JPanel opts = new JPanel(new GridLayout(4, 1, 0, 10));
        opts.setOpaque(false);
        for (int i = 0; i < radios.length; i++) {
            radios[i] = new JRadioButton();
            radios[i].setFont(new Font("SansSerif", Font.PLAIN, 16));
            radios[i].setForeground(NAVY);
            radios[i].setOpaque(true);
            radios[i].setFocusPainted(false);
            radios[i].addActionListener(e -> refreshOptionColors());
            group.add(radios[i]);
            opts.add(radios[i]);
        }
        card.add(opts, BorderLayout.CENTER);
        body.add(card, BorderLayout.CENTER);

        // Next button
        btnNext.addActionListener(e -> goNext());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        foot.setOpaque(false);
        foot.add(btnNext);
        body.add(foot, BorderLayout.SOUTH);

        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private void refreshOptionColors() {
        for (JRadioButton r : radios) {
            boolean sel = r.isSelected();
            r.setBackground(sel ? new Color(225, 234, 255) : Color.WHITE);
            r.setBorder(new CompoundBorder(
                    new LineBorder(sel ? BLUE : new Color(210, 216, 230), sel ? 2 : 1, true),
                    new EmptyBorder(8, 14, 8, 14)));
        }
    }

    private void startQuiz() {
        quiz = loadQuestions();
        Collections.shuffle(quiz);
        cur = 0;
        score = 0;
        cards.show(root, "QUIZ");
        showQuestion();
    }

    private void showQuestion() {
        Question q = quiz.get(cur);
        group.clearSelection();
        refreshOptionColors();
        lblQuestion.setText("<html><body style='width:560px'>" + (cur + 1) + ". " + q.text + "</body></html>");
        for (int i = 0; i < radios.length; i++) radios[i].setText(q.options[i]);
        lblProgress.setText("Question " + (cur + 1) + " of " + quiz.size());
        btnNext.setText(cur == quiz.size() - 1 ? "Finish" : "Next  >");
        timeLeft = TIME_PER_QUESTION;
        updateTimerUI();
        timer.restart();
    }

    private void updateTimerUI() {
        lblTimer.setText("Time Left: " + timeLeft + "s");
        bar.setValue(timeLeft);
        bar.setForeground(timeLeft <= 10 ? RED : timeLeft <= 20 ? ORANGE : GREEN);
    }

    private void tick() {
        timeLeft--;
        updateTimerUI();
        if (timeLeft <= 0) goNext(); // time over -> move to next question automatically
    }

    /** Called when the user clicks Next/Finish (or when time is over) */
    private void goNext() {
        timer.stop();
        int selected = -1;
        for (int i = 0; i < radios.length; i++) if (radios[i].isSelected()) selected = i;
        if (selected == quiz.get(cur).correct) score++;

        cur++;
        if (cur < quiz.size()) showQuestion();
        else finishQuiz();
    }

    private void finishQuiz() {
        String when = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
        appendLine(RESULTS_FILE, currentUser + "," + score + "," + quiz.size() + "," + when);
        JOptionPane.showMessageDialog(this,
                "Test completed! Your answers are submitted.\nAdmin will check your marks.",
                "Quiz Finished", JOptionPane.INFORMATION_MESSAGE);
        cards.show(root, "HOME");
    }

    // ---------- 4. Admin page ----------
    private JPanel buildAdmin() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG);

        GradientPanel head = new GradientPanel(NAVY, BLUE);
        head.setLayout(new BorderLayout());
        head.setBorder(new EmptyBorder(16, 25, 16, 25));
        head.add(label("Admin Dashboard - Student Marks", 22, true, Color.WHITE), BorderLayout.WEST);
        head.add(lblCount, BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);

        adminModel = new DefaultTableModel(
                new String[]{"Rank", "Username", "Score", "Total", "Percentage", "Date & Time"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(adminModel);
        table.setRowHeight(32);
        table.setFont(new Font("SansSerif", Font.PLAIN, 15));
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(200, 215, 250));
        table.getColumnModel().getColumn(0).setMaxWidth(70);

        JTableHeader h = table.getTableHeader();
        h.setBackground(NAVY);
        h.setForeground(Color.WHITE);
        h.setFont(new Font("SansSerif", Font.BOLD, 14));
        h.setPreferredSize(new Dimension(100, 36));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setHorizontalAlignment(c == 1 || c == 5 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!sel) {
                    setBackground(r % 2 == 0 ? Color.WHITE : new Color(238, 243, 253));
                    setForeground(NAVY);
                    if (c == 4) { // green if >= 50%, red otherwise
                        double pct = Double.parseDouble(v.toString().replace("%", ""));
                        setForeground(pct >= 50 ? GREEN : RED);
                    }
                }
                return this;
            }
        });

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(new LineBorder(new Color(210, 216, 230)));
        JPanel mid = new JPanel(new BorderLayout());
        mid.setOpaque(false);
        mid.setBorder(new EmptyBorder(18, 25, 10, 25));
        mid.add(sp, BorderLayout.CENTER);
        p.add(mid, BorderLayout.CENTER);

        RoundButton refresh = new RoundButton("Refresh", BLUE);
        RoundButton logout = new RoundButton("Logout", RED);
        refresh.addActionListener(e -> refreshAdminTable());
        logout.addActionListener(e -> logout());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(0, 0, 8, 15));
        bottom.add(refresh);
        bottom.add(logout);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    /** Loads results.txt, sorts by score (highest first) and shows rank list */
    private void refreshAdminTable() {
        adminModel.setRowCount(0);
        List<String[]> rows = new ArrayList<>();
        for (String line : readLines(RESULTS_FILE)) {
            String[] p = line.split(",");
            if (p.length == 4) rows.add(p);
        }
        try {
            rows.sort((a, b) -> Integer.parseInt(b[1]) - Integer.parseInt(a[1]));
            int rank = 1;
            for (String[] p : rows) {
                int s = Integer.parseInt(p[1]), t = Integer.parseInt(p[2]);
                adminModel.addRow(new Object[]{String.valueOf(rank++), p[0], String.valueOf(s), String.valueOf(t),
                        String.format(java.util.Locale.US, "%.1f%%", s * 100.0 / t), p[3]});
            }
        } catch (NumberFormatException ignored) { }
        lblCount.setText("Total attempts: " + adminModel.getRowCount());
    }

    // ---------- Helpers ----------
    private void logout() {
        timer.stop();
        currentUser = null;
        tfUser.setText("");
        pfPass.setText("");
        cards.show(root, "LOGIN");
    }

    private void msg(String m) {
        JOptionPane.showMessageDialog(this, m);
    }

    /** returns {password, role} or null if user not found */
    private static String[] findUser(String username) {
        for (String line : readLines(USERS_FILE)) {
            String[] p = line.split(",");
            if (p.length == 3 && p[0].equals(username)) return new String[]{p[1], p[2]};
        }
        return null;
    }

    private static List<String> readLines(String file) {
        try {
            return Files.readAllLines(Paths.get(file));
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    private static void appendLine(String file, String line) {
        try {
            Files.write(Paths.get(file), (line + System.lineSeparator()).getBytes(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new QuizSystem().setVisible(true));
    }
}