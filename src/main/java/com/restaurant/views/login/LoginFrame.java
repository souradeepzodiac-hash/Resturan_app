package com.restaurant.views.login;

import com.formdev.flatlaf.FlatClientProperties;
import com.restaurant.config.SettingsCache;
import com.restaurant.models.UserAccount;
import com.restaurant.services.AuthService;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;

public class LoginFrame extends JFrame {
    private final AuthService authService = new AuthService();
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JCheckBox showPassword = new JCheckBox("Show password");
    private final JCheckBox rememberUser = new JCheckBox("Remember username");
    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame() {
        setTitle(SettingsCache.restaurantName() + " — Sign in");
        java.net.URL icon = getClass().getResource("/icons/app.png");
        if (icon != null) {
            setIconImage(new javax.swing.ImageIcon(icon).getImage());
        }
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 620);
        setMinimumSize(new Dimension(860, 540));
        setLocationRelativeTo(null);
        setContentPane(build());
        getRootPane().setDefaultButton(findLoginButton());
        String remembered = authService.rememberedUsername();
        if (!remembered.isBlank()) {
            usernameField.setText(remembered);
            rememberUser.setSelected(true);
            passwordField.requestFocusInWindow();
        }
    }

    private JButton loginButton;

    private JPanel build() {
        JPanel root = new JPanel(new BorderLayout());
        root.add(brandPanel(), BorderLayout.WEST);
        root.add(formPanel(), BorderLayout.CENTER);
        return root;
    }

    private JPanel brandPanel() {
        JPanel brand = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.SIDEBAR);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(UITheme.ACCENT);
                g2.fillRoundRect(36, 70, 72, 72, 20, 20);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 34));
                g2.drawString("GF", 52, 118);
                g2.dispose();
            }
        };
        brand.setPreferredSize(new Dimension(380, 600));
        brand.setLayout(null);
        JLabel name = new JLabel(SettingsCache.restaurantName());
        name.setForeground(Color.WHITE);
        name.setFont(new Font("Segoe UI", Font.BOLD, 28));
        name.setBounds(36, 170, 320, 36);
        JLabel tag = new JLabel("<html>Restaurant POS &amp; operations<br>for the dining room, kitchen and office.</html>");
        tag.setForeground(new Color(0xCBD5E1));
        tag.setFont(UITheme.BODY);
        tag.setBounds(36, 220, 300, 60);
        JLabel offline = new JLabel("Works completely offline");
        offline.setForeground(UITheme.ACCENT);
        offline.setFont(new Font("Segoe UI", Font.BOLD, 12));
        offline.setBounds(36, 300, 300, 24);
        brand.add(name);
        brand.add(tag);
        brand.add(offline);
        return brand;
    }

    private JPanel formPanel() {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setBackground(Color.WHITE);
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(360, 480));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(6, 0, 6, 0);

        JLabel hello = new JLabel("Welcome back");
        hello.setFont(UITheme.TITLE);
        hello.setForeground(UITheme.TEXT);
        JLabel sub = new JLabel("Sign in to continue to the floor.");
        sub.setForeground(UITheme.MUTED);

        usernameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Username");
        passwordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Password");
        usernameField.setPreferredSize(new Dimension(320, 40));
        passwordField.setPreferredSize(new Dimension(320, 40));
        showPassword.setOpaque(false);
        rememberUser.setOpaque(false);
        showPassword.addActionListener(e -> passwordField.setEchoChar(showPassword.isSelected() ? (char) 0 : '•'));
        passwordField.setEchoChar('•');
        errorLabel.setForeground(UITheme.DANGER);
        errorLabel.setFont(UITheme.SMALL);

        loginButton = UiComponents.primaryButton("Sign in");
        loginButton.setPreferredSize(new Dimension(320, 42));
        loginButton.addActionListener(e -> attemptLogin());
        JButton createAccount = UiComponents.secondaryButton("Create new account");
        createAccount.setPreferredSize(new Dimension(320, 42));
        createAccount.addActionListener(e -> openCreateAccount());

        int y = 0;
        c.gridy = y++;
        form.add(hello, c);
        c.gridy = y++;
        form.add(sub, c);
        c.gridy = y++;
        form.add(UiComponents.labeled("Username", usernameField), c);
        c.gridy = y++;
        form.add(UiComponents.labeled("Password", passwordField), c);
        c.gridy = y++;
        form.add(showPassword, c);
        c.gridy = y++;
        form.add(rememberUser, c);
        c.gridy = y++;
        form.add(errorLabel, c);
        c.gridy = y++;
        form.add(loginButton, c);
        c.gridy = y++;
        form.add(createAccount, c);
        wrap.add(form);
        return wrap;
    }

    private JButton findLoginButton() {
        return loginButton;
    }

    private void attemptLogin() {
        errorLabel.setText(" ");
        try {
            char[] secret = passwordField.getPassword();
            UserAccount user;
            try {
                user = authService.login(usernameField.getText(), new String(secret));
            } finally {
                java.util.Arrays.fill(secret, '\0');
                passwordField.setText("");
            }
            authService.rememberUsername(usernameField.getText(), rememberUser.isSelected());
            if (user.isMustChangePassword()) {
                ChangePasswordDialog dialog = new ChangePasswordDialog(this, user.getUserId(), true);
                dialog.setVisible(true);
                if (!dialog.isChanged()) {
                    authService.logout();
                    errorLabel.setText("Password was not changed. Sign in again, or create a new account.");
                    return;
                }
            }
            MainFrame main = new MainFrame();
            main.setVisible(true);
            dispose();
        } catch (Exception ex) {
            if (ex instanceof com.restaurant.utils.ValidationException) {
                errorLabel.setText(ex.getMessage());
            } else {
                errorLabel.setText("Unable to sign in.");
                Dialogs.handle(this, ex);
            }
        }
    }

    private void openCreateAccount() {
        errorLabel.setText(" ");
        CreateAccountDialog dialog = new CreateAccountDialog(this);
        dialog.setVisible(true);
        if (dialog.getCreatedUsername() != null) {
            usernameField.setText(dialog.getCreatedUsername());
            passwordField.requestFocusInWindow();
        }
    }
}
