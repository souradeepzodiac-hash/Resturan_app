package com.restaurant.views.shell;

import com.restaurant.config.SettingsCache;
import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.services.AuthService;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.customers.CustomerPanel;
import com.restaurant.views.dashboard.DashboardPanel;
import com.restaurant.views.employees.EmployeePanel;
import com.restaurant.views.inventory.InventoryPanel;
import com.restaurant.views.kitchen.KitchenPanel;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.login.ChangePasswordDialog;
import com.restaurant.views.login.LoginFrame;
import com.restaurant.views.menu.MenuManagementPanel;
import com.restaurant.views.orders.OrderManagementPanel;
import com.restaurant.views.pos.PosPanel;
import com.restaurant.views.reports.ReportsPanel;
import com.restaurant.views.settings.SettingsPanel;
import com.restaurant.views.tables.TableManagementPanel;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<AppModule, Supplier<JPanel>> factories = new LinkedHashMap<>();
    private final Map<AppModule, JPanel> created = new LinkedHashMap<>();
    private final JLabel titleLabel = new JLabel();
    private SidebarPanel sidebar;

    public MainFrame() {
        setTitle(SettingsCache.restaurantName() + " — Restaurant Management");
        java.net.URL icon = getClass().getResource("/icons/app.png");
        if (icon != null) {
            setIconImage(new javax.swing.ImageIcon(icon).getImage());
        }
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 820);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        registerModules();
        JPanel root = new JPanel(new BorderLayout());
        sidebar = new SidebarPanel(this::showModule, this::logout);
        root.add(sidebar, BorderLayout.WEST);
        JPanel center = new JPanel(new BorderLayout());
        center.add(header(), BorderLayout.NORTH);
        content.setBackground(UITheme.CONTENT_BG);
        center.add(content, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);
        setContentPane(root);
        installIdleWatch();
        AppModule first = SessionContext.canAccess(AppModule.DASHBOARD) ? AppModule.DASHBOARD : AppModule.POS;
        showModule(first);
    }

    private void installIdleWatch() {
        java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(event -> SessionContext.touch(),
                java.awt.AWTEvent.MOUSE_EVENT_MASK | java.awt.AWTEvent.KEY_EVENT_MASK);
        new javax.swing.Timer(30_000, e -> {
            if (SessionContext.isIdleTimedOut()) {
                ((javax.swing.Timer) e.getSource()).stop();
                com.restaurant.views.common.Dialogs.info(this,
                        "You were signed out after 15 minutes of inactivity.");
                logout();
            }
        }).start();
    }

    private JPanel header() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.LINE),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)));
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(UITheme.TEXT);
        JLabel restaurant = new JLabel(SettingsCache.restaurantName());
        restaurant.setForeground(UITheme.MUTED);
        JPanel left = new JPanel(new GridLayout(2, 1));
        left.setOpaque(false);
        left.add(titleLabel);
        left.add(restaurant);
        JLabel user = new JLabel(SessionContext.getDisplayName() + "  ·  " + SessionContext.getRole().displayName(),
                SwingConstants.RIGHT);
        user.setForeground(UITheme.TEXT);
        user.setFont(UITheme.BODY);
        javax.swing.JButton changePassword = UiComponents.secondaryButton("Change password");
        changePassword.addActionListener(e -> {
            ChangePasswordDialog dialog = new ChangePasswordDialog(this, SessionContext.getUserId(), false);
            dialog.setVisible(true);
        });
        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(user);
        right.add(changePassword);
        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void registerModules() {
        factories.put(AppModule.DASHBOARD, DashboardPanel::new);
        factories.put(AppModule.POS, PosPanel::new);
        factories.put(AppModule.KITCHEN, KitchenPanel::new);
        factories.put(AppModule.ORDERS, OrderManagementPanel::new);
        factories.put(AppModule.TABLES, TableManagementPanel::new);
        factories.put(AppModule.MENU, MenuManagementPanel::new);
        factories.put(AppModule.INVENTORY, InventoryPanel::new);
        factories.put(AppModule.CUSTOMERS, CustomerPanel::new);
        factories.put(AppModule.EMPLOYEES, EmployeePanel::new);
        factories.put(AppModule.REPORTS, ReportsPanel::new);
        factories.put(AppModule.SETTINGS, SettingsPanel::new);
    }

    public void showModule(AppModule module) {
        if (!SessionContext.canAccess(module)) {
            return;
        }
        JPanel panel = created.computeIfAbsent(module, m -> {
            JPanel createdPanel = factories.get(m).get();
            content.add(createdPanel, m.name());
            return createdPanel;
        });
        if (panel instanceof Refreshable refreshable) {
            refreshable.refresh();
        }
        cards.show(content, module.name());
        titleLabel.setText(module.getTitle());
        if (sidebar != null) {
            sidebar.setActive(module);
        }
    }

    private void logout() {
        new AuthService().logout();
        LoginFrame login = new LoginFrame();
        login.setVisible(true);
        dispose();
    }

    public interface Refreshable {
        void refresh();
    }
}
