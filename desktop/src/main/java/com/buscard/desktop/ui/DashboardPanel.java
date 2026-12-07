package com.buscard.desktop.ui;

import com.buscard.desktop.AppContext;
import com.buscard.desktop.net.Api.Summary;
import com.buscard.desktop.net.LocalStorageException;
import com.buscard.desktop.service.Money;
import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Màn hình đầu tiên của Admin: số liệu hôm nay, việc cần chú ý và lối tắt cho việc hằng ngày. */
public final class DashboardPanel extends JPanel {

    private record Data(Summary today, Summary week) {
    }

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final AppContext app;
    private final Navigator nav;
    private final JLabel rides = tileValue();
    private final JLabel revenue = tileValue();
    private final JLabel topUps = tileValue();
    private final JLabel activeCards = tileValue();
    private final JLabel anomalies = countLabel();
    private final JLabel blacklisted = countLabel();
    private final JLabel rejected = countLabel();
    private final JLabel pending = countLabel();
    private final JLabel updated = UiTheme.muted(" ");
    private final JTextField query = new JTextField(22);

    public DashboardPanel(AppContext app, Navigator nav) {
        this.app = app;
        this.nav = nav;
        UiTheme.screen(this);

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(UiTheme.row(UiTheme.button("Làm mới", this::load), updated), BorderLayout.NORTH);
        JPanel tiles = new JPanel(new GridLayout(1, 0, 12, 0));
        tiles.setOpaque(false);
        tiles.add(tile("Lượt khách hôm nay", rides));
        tiles.add(tile("Doanh thu hôm nay", revenue));
        tiles.add(tile("Tiền nạp vào ví hôm nay", topUps));
        tiles.add(tile("Thẻ đang hoạt động", activeCards));
        north.add(tiles, BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);

        JPanel attention = new JPanel(new GridBagLayout());
        attention.setOpaque(false);
        attentionRow(attention, 0, anomalies, "Giao dịch bất thường trong 7 ngày", Navigator.SECURITY);
        attentionRow(attention, 1, blacklisted, "Thẻ trong danh sách đen", Navigator.SECURITY);
        attentionRow(attention, 2, rejected, "Giao dịch bị Backend từ chối (máy này)", Navigator.MONITOR);
        attentionRow(attention, 3, pending, "Giao dịch chờ gửi lên Backend (máy này)", Navigator.MONITOR);
        JPanel attentionBox = new JPanel(new BorderLayout());
        attentionBox.add(attention, BorderLayout.NORTH);

        query.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tên, số điện thoại hoặc mã thẻ");
        query.addActionListener(e -> nav.search(query.getText().trim()));
        JPanel quick = new JPanel(new BorderLayout(0, 12));
        JPanel search = new JPanel(new BorderLayout(8, 0));
        search.setOpaque(false);
        search.add(query, BorderLayout.CENTER);
        search.add(UiTheme.primary("Tìm kiếm", () -> nav.search(query.getText().trim())), BorderLayout.EAST);
        quick.add(search, BorderLayout.NORTH);
        JPanel shortcuts = new JPanel(new GridLayout(0, 1, 0, 8));
        shortcuts.setOpaque(false);
        shortcuts.add(shortcut("Đăng ký hành khách mới", "Nhập hồ sơ, sau đó phát hành thẻ ngay",
                nav::registerPassenger));
        shortcuts.add(shortcut("Phát hành hoặc cấp lại thẻ", "Cắm thẻ trắng vào khe rồi điền form",
                () -> nav.open(Navigator.CARD_IN_SLOT)));
        shortcuts.add(shortcut("Mở báo cáo", "Lượt khách và doanh thu theo tuyến, theo ngày",
                () -> nav.open(Navigator.REPORTS)));
        quick.add(shortcuts, BorderLayout.CENTER);

        JPanel center = new JPanel(new GridLayout(1, 2, 14, 0));
        center.setOpaque(false);
        center.add(top(UiTheme.createSectionCard("Cần chú ý", attentionBox)));
        center.add(top(UiTheme.createSectionCard("Thao tác nhanh", quick)));
        add(center, BorderLayout.CENTER);
    }

    public void load() {
        showLocalQueue();
        LocalDate today = LocalDate.now();
        Async.net(this, () -> new Data(app.backend.summary(today, today),
                app.backend.summary(today.minusDays(6), today)), this::show);
    }

    private void show(Data d) {
        Summary s = d.today();
        rides.setText(Money.number(s.rides()));
        revenue.setText(Money.format(s.fareRevenue() + s.penaltyRevenue() + s.passRevenue()));
        topUps.setText(Money.format(s.topUpTotal()));
        activeCards.setText(Money.number(s.activeCards()));
        count(anomalies, d.week().anomalies(), UiTheme.DANGER);
        count(blacklisted, s.blacklistedCards(), UiTheme.WARNING);
        nav.badge(Navigator.SECURITY, d.week().anomalies());
        updated.setText("Cập nhật lúc " + LocalTime.now().format(HH_MM));
        showLocalQueue();
    }

    /** Hàng đợi nằm trên máy này nên đọc được cả khi Backend mất kết nối. */
    private void showLocalQueue() {
        try {
            count(rejected, app.queue.rejected().size(), UiTheme.DANGER);
            count(pending, app.queue.size(), UiTheme.WARNING);
        } catch (LocalStorageException e) {
            rejected.setText("?");
            pending.setText("?");
        }
    }

    private static void count(JLabel label, long value, Color whenNonZero) {
        label.setText(Money.number(value));
        label.setForeground(value > 0 ? whenNonZero : UiTheme.SUCCESS);
    }

    private static JLabel tileValue() {
        JLabel l = new JLabel("-");
        l.setFont(UiTheme.font(Font.BOLD, 22));
        l.setForeground(UiTheme.TEXT_PRIMARY);
        return l;
    }

    private static JLabel countLabel() {
        JLabel l = new JLabel("-");
        l.setFont(UiTheme.font(Font.BOLD, 20));
        l.setHorizontalAlignment(JLabel.RIGHT);
        return l;
    }

    private static JPanel tile(String name, JLabel value) {
        JPanel body = new JPanel(new BorderLayout(0, 6));
        JLabel n = UiTheme.muted(name);
        n.setFont(UiTheme.font(Font.PLAIN, 12));
        body.add(n, BorderLayout.NORTH);
        body.add(value, BorderLayout.CENTER);
        return UiTheme.createSectionCard(null, body);
    }

    private void attentionRow(JPanel grid, int y, JLabel count, String text, String screen) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.insets = new Insets(6, 0, 6, 12);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.ipadx = 10;
        c.fill = GridBagConstraints.HORIZONTAL;
        grid.add(count, c);
        c.gridx = 1;
        c.weightx = 1;
        c.ipadx = 0;
        grid.add(new JLabel(text), c);
        c.gridx = 2;
        c.weightx = 0;
        c.insets = new Insets(6, 0, 6, 0);
        grid.add(UiTheme.button("Mở", () -> nav.open(screen)), c);
    }

    private static JButton shortcut(String title, String hint, Runnable action) {
        JButton b = UiTheme.button("<html><b>" + title + "</b><br><span style='color:#64748B'>" + hint
                + "</span></html>", action);
        b.setHorizontalAlignment(JButton.LEFT);
        b.setMargin(new Insets(8, 12, 8, 12));
        return b;
    }

    /** Thẻ giữ chiều cao tự nhiên ở đầu cột thay vì giãn hết chiều cao. */
    private static JPanel top(JPanel card) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(card, BorderLayout.NORTH);
        p.setBorder(BorderFactory.createEmptyBorder());
        return p;
    }
}
