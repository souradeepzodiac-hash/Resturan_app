package com.restaurant.views.login;

import com.restaurant.services.AuthService;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;

public class CreateAccountDialog extends JDialog {
    private final JTextField nameField = UiComponents.field("Full name");
    private final JTextField usernameField = UiComponents.field("Username");
    private final JTextField phoneField = UiComponents.field("Phone (optional)");
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();
    private String createdUsername;

    public CreateAccountDialog(Frame owner) {
        super(owner, "Create new account", true);
        setSize(460, 460);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel title = UiComponents.heading("Create new account");
        JLabel hint = UiComponents.muted("This creates a new cashier login. It does not change an existing account.");

        JPanel form = new JPanel(new GridLayout(0, 1, 8, 8));
        form.setOpaque(false);
        form.add(UiComponents.labeled("Full name", nameField));
        form.add(UiComponents.labeled("Username", usernameField));
        form.add(UiComponents.labeled("Phone (optional)", phoneField));
        form.add(UiComponents.labeled("Password", passwordField));
        form.add(UiComponents.labeled("Confirm password", confirmField));

        JButton create = UiComponents.primaryButton("Create account");
        JButton cancel = UiComponents.secondaryButton("Cancel");
        create.addActionListener(e -> submit());
        cancel.addActionListener(e -> dispose());

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        south.setOpaque(false);
        south.add(cancel);
        south.add(create);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setOpaque(false);
        center.add(hint, BorderLayout.NORTH);
        center.add(form, BorderLayout.CENTER);

        root.add(title, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        getContentPane().setBackground(UITheme.CARD);
        getRootPane().setDefaultButton(create);
    }

    private void submit() {
        try {
            String password = new String(passwordField.getPassword());
            String confirm = new String(confirmField.getPassword());
            new AuthService().register(nameField.getText(), usernameField.getText(), password, confirm, phoneField.getText());
            createdUsername = usernameField.getText().trim();
            Dialogs.info(this, "Account created. Sign in with your new username and password.");
            dispose();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    public String getCreatedUsername() {
        return createdUsername;
    }
}
