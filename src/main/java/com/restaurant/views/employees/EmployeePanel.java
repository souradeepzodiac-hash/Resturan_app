package com.restaurant.views.employees;

import com.restaurant.models.Employee;
import com.restaurant.security.UserRole;
import com.restaurant.services.EmployeeService;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;

public class EmployeePanel extends JPanel implements MainFrame.Refreshable {
    private final EmployeeService employeeService = new EmployeeService();
    private final JTextField search = UiComponents.field("Search employee");
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
            "ID", "Name", "Phone", "Email", "Position", "Username", "Role", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Employee> rows = List.of();

    public EmployeePanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UITheme.CONTENT_BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel bar = UiComponents.toolbar();
        JButton find = UiComponents.primaryButton("Search");
        JButton add = UiComponents.secondaryButton("Add");
        JButton edit = UiComponents.secondaryButton("Edit");
        JButton disable = UiComponents.secondaryButton("Disable");
        JButton reset = UiComponents.secondaryButton("Reset password");
        find.addActionListener(e -> refresh());
        add.addActionListener(e -> edit(null));
        edit.addActionListener(e -> {
            Employee emp = selected();
            if (emp != null) {
                edit(emp);
            }
        });
        disable.addActionListener(e -> {
            Employee emp = selected();
            if (emp != null && Dialogs.confirm(this, "Disable " + emp.getFullName() + "?")) {
                employeeService.disable(emp.getEmployeeId());
                refresh();
            }
        });
        reset.addActionListener(e -> resetPassword());
        bar.add(search);
        bar.add(find);
        bar.add(add);
        bar.add(edit);
        bar.add(disable);
        bar.add(reset);
        add(bar, BorderLayout.NORTH);
        add(UiComponents.tablePane(table), BorderLayout.CENTER);
        refresh();
    }

    private Employee selected() {
        int view = table.getSelectedRow();
        if (view < 0) {
            Dialogs.warn(this, "Select an employee first.");
            return null;
        }
        return rows.get(table.convertRowIndexToModel(view));
    }

    private void edit(Employee existing) {
        JTextField name = UiComponents.field("Name");
        JTextField phone = UiComponents.field("Phone");
        JTextField email = UiComponents.field("Email");
        JTextField position = UiComponents.field("Position");
        JComboBox<String> status = new JComboBox<>(new String[]{"Active", "Disabled"});
        JTextField username = UiComponents.field("Username");
        JPasswordField password = new JPasswordField();
        JComboBox<UserRole> role = new JComboBox<>(UserRole.values());
        JCheckBox createLogin = new JCheckBox("Create / update login", true);
        if (existing != null) {
            name.setText(existing.getFullName());
            phone.setText(existing.getPhone());
            email.setText(existing.getEmail());
            position.setText(existing.getPosition());
            status.setSelectedItem(existing.getEmployeeStatus());
            username.setText(existing.getUsername());
            if (existing.getRole() != null) {
                role.setSelectedItem(existing.getRole());
            }
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(UiComponents.labeled("Name", name));
        form.add(UiComponents.labeled("Phone", phone));
        form.add(UiComponents.labeled("Email", email));
        form.add(UiComponents.labeled("Position", position));
        form.add(UiComponents.labeled("Status", status));
        form.add(UiComponents.labeled("Username", username));
        form.add(UiComponents.labeled("Password (new users)", password));
        form.add(UiComponents.labeled("Role", role));
        form.add(createLogin);
        if (JOptionPane.showConfirmDialog(this, form, existing == null ? "Add employee" : "Edit employee",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Employee emp = existing == null ? new Employee() : existing;
            emp.setFullName(name.getText());
            emp.setPhone(phone.getText());
            emp.setEmail(email.getText());
            emp.setPosition(position.getText());
            emp.setEmployeeStatus(String.valueOf(status.getSelectedItem()));
            if (emp.getDateJoined() == null) {
                emp.setDateJoined(LocalDate.now());
            }
            employeeService.save(emp, username.getText(), new String(password.getPassword()),
                    (UserRole) role.getSelectedItem(), createLogin.isSelected());
            refresh();
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void resetPassword() {
        Employee emp = selected();
        if (emp == null || emp.getUserId() == null) {
            Dialogs.warn(this, "That employee does not have a login.");
            return;
        }
        String pwd = JOptionPane.showInputDialog(this, "New temporary password");
        if (pwd == null) {
            return;
        }
        try {
            employeeService.resetPassword(emp.getUserId(), pwd);
            Dialogs.info(this, "Password reset. The employee must change it at next login.");
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    @Override
    public void refresh() {
        rows = employeeService.search(search.getText());
        model.setRowCount(0);
        for (Employee e : rows) {
            model.addRow(new Object[]{
                    e.getEmployeeId(), e.getFullName(), e.getPhone(), e.getEmail(), e.getPosition(),
                    e.getUsername(), e.getRole() == null ? "" : e.getRole().displayName(), e.getEmployeeStatus()
            });
        }
    }
}
