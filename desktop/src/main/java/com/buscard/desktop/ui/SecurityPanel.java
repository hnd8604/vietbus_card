package com.buscard.desktop.ui;

import com.buscard.desktop.AppContext;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

/** Cảnh báo gian lận và danh sách đen trên cùng một màn hình, vì xử lý cảnh báo thường dẫn tới chặn thẻ. */
public final class SecurityPanel extends JPanel {

    private final JTabbedPane tabs = new JTabbedPane();
    private final TransactionPanel anomalies;
    private final BlacklistPanel blacklist;

    public SecurityPanel(AppContext app) {
        UiTheme.screen(this);
        anomalies = new TransactionPanel(app);
        blacklist = new BlacklistPanel(app);
        // Các panel con đã có lề của một màn hình; trong tab chỉ cần khoảng cách phía trên.
        anomalies.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        blacklist.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        tabs.addTab("Cảnh báo gian lận", anomalies);
        tabs.addTab("Danh sách đen", blacklist);
        tabs.addChangeListener(e -> load());
        add(tabs, BorderLayout.CENTER);
    }

    public void load() {
        if (tabs.getSelectedComponent() == anomalies) {
            anomalies.load();
        } else {
            blacklist.load();
        }
    }
}
