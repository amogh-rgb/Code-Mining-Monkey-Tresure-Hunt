// LoginRegister.java
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * Lightweight emoji login/register with theme & difficulty.
 * Launches CodeMiningGame with (username, rows, cols, levelName, themeName).
 */
public class LoginRegister extends JFrame {
    private final JTextField loginUser = new JTextField(14);
    private final JPasswordField loginPass = new JPasswordField(14);
    private final JTextField regUser = new JTextField(14);
    private final JPasswordField regPass = new JPasswordField(14);

    private final JComboBox<String> difficultyCombo = new JComboBox<>(new String[] {"Easy", "Medium", "Hard"});
    private final JComboBox<String> themeCombo = new JComboBox<>(new String[] {"Colorful", "Light", "Dark"});

    public LoginRegister() {
        setTitle("✨ Code Mining — Login / Register");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(560, 440);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                Color a = new Color(250,250,255);
                Color b = new Color(240,255,250);
                g2.setPaint(new GradientPaint(0,0,a,getWidth(),getHeight(), b));
                g2.fillRect(0,0,getWidth(),getHeight());
            }
        };
        root.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8,8,8,8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("⛏️ Code Mining", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI Emoji", Font.BOLD, 30));
        title.setForeground(new Color(30,30,50));
        gbc.gridx=0; gbc.gridy=0; gbc.gridwidth=3;
        root.add(title, gbc);

        JLabel avatar = new JLabel("🐵", SwingConstants.CENTER);
        avatar.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        gbc.gridy=1; gbc.gridwidth=1; gbc.gridx=0;
        root.add(avatar, gbc);

        JPanel topRight = new JPanel();
        topRight.setOpaque(false);
        topRight.add(new JLabel("Theme:"));
        topRight.add(themeCombo);
        topRight.add(new JLabel("Level:"));
        topRight.add(difficultyCombo);
        gbc.gridx=1; gbc.gridy=1; gbc.gridwidth=2;
        root.add(topRight, gbc);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Login", buildLoginPanel());
        tabs.addTab("Register", buildRegisterPanel());
        gbc.gridx=0; gbc.gridy=2; gbc.gridwidth=3; gbc.fill=GridBagConstraints.BOTH; gbc.weightx=1; gbc.weighty=1;
        root.add(tabs, gbc);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        JButton guestBtn = new JButton("🎮 Play as Guest");
        guestBtn.addActionListener(e -> startGuest());
        JButton exitBtn = new JButton("🚪 Exit");
        exitBtn.addActionListener(e -> System.exit(0));
        footer.add(guestBtn);
        footer.add(exitBtn);
        gbc.gridy=3; gbc.weighty=0; gbc.fill=GridBagConstraints.NONE;
        root.add(footer, gbc);

        add(root);
        setVisible(true);
    }

    private JPanel buildLoginPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6,6,6,6);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx=0; c.gridy=0; p.add(new JLabel("👤 Username:"), c);
        c.gridx=1; p.add(loginUser, c);
        c.gridx=0; c.gridy=1; p.add(new JLabel("🔒 Password:"), c);
        c.gridx=1; p.add(loginPass, c);

        JButton btnLogin = new JButton("🚀 Login");
        btnLogin.addActionListener(e -> doLogin());
        JButton btnClear = new JButton("✖ Clear");
        btnClear.addActionListener(e -> { loginUser.setText(""); loginPass.setText(""); });

        JPanel row = new JPanel();
        row.add(btnLogin); row.add(btnClear);
        c.gridx=0; c.gridy=2; c.gridwidth=2;
        p.add(row, c);
        return p;
    }

    private JPanel buildRegisterPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6,6,6,6);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx=0; c.gridy=0; p.add(new JLabel("👤 Username:"), c);
        c.gridx=1; p.add(regUser, c);
        c.gridx=0; c.gridy=1; p.add(new JLabel("🔒 Password:"), c);
        c.gridx=1; p.add(regPass, c);

        JButton btnReg = new JButton("✅ Register");
        btnReg.addActionListener(e -> doRegister());
        JButton btnClr = new JButton("✖ Clear");
        btnClr.addActionListener(e -> { regUser.setText(""); regPass.setText(""); });

        JPanel row = new JPanel();
        row.add(btnReg); row.add(btnClr);
        c.gridx=0; c.gridy=2; c.gridwidth=2;
        p.add(row, c);
        return p;
    }

    private void doLogin() {
        String u = loginUser.getText().trim();
        String p = new String(loginPass.getPassword()).trim();
        if (u.isEmpty() || p.isEmpty()) { JOptionPane.showMessageDialog(this, "Enter username and password."); return; }
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE username=? AND password=?");
            ps.setString(1, u); ps.setString(2, p);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                JOptionPane.showMessageDialog(this, "Welcome back, " + u + "!");
                launchGame(u);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid credentials.");
            }
        } catch (Exception ex) {
            // fail gracefully — still allow guest play
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "DB error (login). You can try Guest play.");
        }
    }

    private void doRegister() {
        String u = regUser.getText().trim();
        String p = new String(regPass.getPassword()).trim();
        if (u.isEmpty() || p.isEmpty()) { JOptionPane.showMessageDialog(this, "Enter username and password."); return; }
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement ps = conn.prepareStatement("INSERT INTO users(username,password) VALUES(?,?)");
            ps.setString(1, u); ps.setString(2, p);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Registered successfully! You can login now.");
            regUser.setText(""); regPass.setText("");
        } catch (java.sql.SQLIntegrityConstraintViolationException dup) {
            JOptionPane.showMessageDialog(this, "Username already exists.");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "DB error (register).");
        }
    }

    private void startGuest() {
        launchGame("Guest");
    }

    private void launchGame(String username) {
        String level = (String) difficultyCombo.getSelectedItem();
        String theme = (String) themeCombo.getSelectedItem();
        int[] size;
        switch (level) {
            case "Easy": size = new int[]{5,5}; break;
            case "Medium": size = new int[]{7,7}; break;
            case "Hard": size = new int[]{9,9}; break;
            default: size = new int[]{6,6};
        }
        SwingUtilities.invokeLater(() -> new CodeMiningGame(username, size[0], size[1], level, theme));
        dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(LoginRegister::new);
    }
}
