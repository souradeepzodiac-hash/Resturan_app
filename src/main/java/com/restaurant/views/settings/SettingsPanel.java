package com.restaurant.views.settings;

import com.restaurant.config.AppPaths;
import com.restaurant.config.SettingsCache;
import com.restaurant.models.AppSetting;
import com.restaurant.services.BackupService;
import com.restaurant.services.SettingsService;
import com.restaurant.views.common.Dialogs;
import com.restaurant.views.common.UITheme;
import com.restaurant.views.common.UiComponents;
import com.restaurant.views.shell.MainFrame;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.File;
import java.nio.file.Path;
import java.util.Map;

public class SettingsPanel extends JPanel implements MainFrame.Refreshable {
    private final SettingsService settingsService = new SettingsService();
    private final BackupService backupService = new BackupService();
    private final JTextField name = UiComponents.field("Restaurant name");
    private final JTextField address = UiComponents.field("Address");
    private final JTextField phone = UiComponents.field("Phone");
    private final JTextField tax = UiComponents.field("10");
    private final JTextField currency = UiComponents.field("$");
    private final JTextField footer = UiComponents.field("Thank You!");
    private final JTextField tables = UiComponents.field("15");
    private final JTextField backup = UiComponents.field(AppPaths.getBackupDir().toString());
    private final JCheckBox allowNeg = new JCheckBox("Allow inventory to go below zero");

    public SettingsPanel() {
        setLayout(new BorderLayout(16, 16));
        setBackground(UITheme.CONTENT_BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel form = UiComponents.card();
        JPanel grid = new JPanel(new GridLayout(0, 2, 12, 12));
        grid.setOpaque(false);
        grid.add(UiComponents.labeled("Restaurant name", name));
        grid.add(UiComponents.labeled("Phone", phone));
        grid.add(UiComponents.labeled("Address", address));
        grid.add(UiComponents.labeled("GST / tax rate %", tax));
        grid.add(UiComponents.labeled("Currency symbol", currency));
        grid.add(UiComponents.labeled("Default table count", tables));
        grid.add(UiComponents.labeled("Receipt footer", footer));
        grid.add(UiComponents.labeled("Backup folder", backup));
        allowNeg.setOpaque(false);
        grid.add(allowNeg);
        form.add(grid, BorderLayout.CENTER);
        JPanel actions = UiComponents.toolbar();
        JButton save = UiComponents.primaryButton("Save settings");
        JButton browse = UiComponents.secondaryButton("Browse backup folder");
        JButton doBackup = UiComponents.secondaryButton("Backup database");
        JButton restore = UiComponents.dangerButton("Restore database");
        save.addActionListener(e -> save());
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(backup.getText());
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                backup.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        doBackup.addActionListener(e -> backup());
        restore.addActionListener(e -> restore());
        actions.add(save);
        actions.add(browse);
        actions.add(doBackup);
        actions.add(restore);
        add(form, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        refresh();
    }

    private void save() {
        try {
            settingsService.save(name.getText(), address.getText(), phone.getText(), tax.getText(),
                    currency.getText(), footer.getText(), tables.getText(), backup.getText(), allowNeg.isSelected());
            Dialogs.info(this, "Settings saved.");
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void backup() {
        try {
            Path dir = Path.of(backup.getText().isBlank() ? AppPaths.getBackupDir().toString() : backup.getText());
            Path file = backupService.backupTo(dir);
            Dialogs.info(this, "Backup saved to:\n" + file);
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    private void restore() {
        if (!Dialogs.confirm(this, "Restoring replaces the live database. A safety copy is made first. Continue?")) {
            return;
        }
        JFileChooser chooser = new JFileChooser(backup.getText());
        chooser.setDialogTitle("Select backup file");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            backupService.restoreFrom(file.toPath());
            Dialogs.info(this, "Database restored. Some screens may need to be reopened.");
        } catch (Exception ex) {
            Dialogs.handle(this, ex);
        }
    }

    @Override
    public void refresh() {
        Map<String, String> map = settingsService.load();
        name.setText(map.getOrDefault(AppSetting.RESTAURANT_NAME, SettingsCache.restaurantName()));
        address.setText(map.getOrDefault(AppSetting.ADDRESS, ""));
        phone.setText(map.getOrDefault(AppSetting.PHONE, ""));
        tax.setText(map.getOrDefault(AppSetting.TAX_RATE, "10"));
        currency.setText(map.getOrDefault(AppSetting.CURRENCY, "$"));
        footer.setText(map.getOrDefault(AppSetting.RECEIPT_FOOTER, "Thank You!"));
        tables.setText(map.getOrDefault(AppSetting.DEFAULT_TABLE_COUNT, "15"));
        backup.setText(map.getOrDefault(AppSetting.BACKUP_LOCATION, AppPaths.getBackupDir().toString()));
        allowNeg.setSelected(Boolean.parseBoolean(map.getOrDefault(AppSetting.ALLOW_NEGATIVE_STOCK, "false")));
    }
}
