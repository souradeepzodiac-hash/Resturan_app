package com.restaurant.views.login;

import com.restaurant.security.SessionContext;
import com.restaurant.services.AuthService;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;

public class ChangePasswordDialog extends JDialog {
    private final JPasswordField currentField = new JPasswordField();
    private final JPasswordField newField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();
    private boolean changed;

    public ChangePasswordDialog(Frame owner, int userId, boolean required) {
        super(owner, required ? "Change password before continuing" : "Change password", true);
        setSize(440, 360);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 20, 20, 20));
        String who = SessionContext.isLoggedIn() ? SessionContext.getCurrentUser().getUsername() : "";
        JLabel title = UiComponents.heading(required ? "Password change required" : "Change your password");
        JLabel hint = UiComponents.muted(who.isBlank()
                ? "Use at least 8 characters with a letter and a number. Cancel returns to sign in."
                : "This updates the password for \"" + who + "\" only. Cancel closes this window.");

        JPanel form = new JPanel(new GridLayout(0, 1, 8, 8));
        form.setOpaque(false);
        form.add(UiComponents.labeled("Current password", currentField));
        form.add(UiComponents.labeled("New password", newField));
        form.add(UiComponents.labeled("Confirm new password", confirmField));

        JButton save = UiComponents.primaryButton("Update password");
        JButton cancel = UiComponents.secondaryButton("Cancel");
        save.addActionListener(e -> {
            try {
                String next = new String(newField.getPassword());
                String confirm = new String(confirmField.getPassword());
                if (!next.equals(confirm)) {
                    Dialogs.warn(this, "The new passwords do not match.");
                    return;
                }
                new AuthService().changePassword(userId, new String(currentField.getPassword()), next);
                changed = true;
                dispose();
            } catch (Exception ex) {
                Dialogs.handle(this, ex);
            }
        });
        cancel.addActionListener(e -> {
            changed = false;
            dispose();
        });

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        south.setOpaque(false);
        south.add(cancel);
        south.add(save);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setOpaque(false);
        center.add(hint, BorderLayout.NORTH);
        center.add(form, BorderLayout.CENTER);

        root.add(title, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        getContentPane().setBackground(UITheme.CARD);
        getRootPane().setDefaultButton(save);
    }

    public boolean isChanged() {
        return changed;
    }
}
