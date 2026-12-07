package com.buscard.desktop.ui;

import com.buscard.desktop.AppContext;
import com.buscard.desktop.net.Api.Passenger;
import com.buscard.desktop.net.Api.Role;
import com.buscard.desktop.net.Api.Route;
import com.buscard.desktop.net.LocalStorageException;
import com.buscard.desktop.service.BackgroundSync;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Mọi thứ sau khi đăng nhập: thanh bên chia nhóm theo vai trò, tiêu đề màn hình, khe thẻ (chỉ ở màn hình cần thẻ)
 * và vùng tài khoản, kết nối, hàng đợi ở đáy thanh bên.
 */
public final class MainPanel extends JPanel {

    /** Một màn hình trên thanh bên. {@code needsCard}: hiện thanh khe thẻ phía trên. */
    private record Screen(String title, String subtitle, Component panel, Runnable loader, boolean needsCard) {
    }

    private final AppContext app;
    private final Role role;
    private final boolean offline;
    private final Map<String, Screen> screens = new LinkedHashMap<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel title = UiTheme.heading(" ");
    private final JLabel subtitle = UiTheme.muted(" ");
    private final JLabel who = new JLabel(" ");
    private final JLabel status = new JLabel("Đang kiểm tra Backend...");
    private final JLabel queueStatus = UiTheme.muted(" ");
    private final JLabel problemText = new JLabel(" ");
    private final JPanel problem = UiTheme.banner(problemText, UiTheme.Tone.BAD);
    private final Navigator navigator = new Nav();

    private SideNav nav;
    private CardSlotPanel slotBar;
    private String current;
    private KioskPanel kiosk;
    private TerminalPanel terminal;
    private ReportPanel reports;
    private TripPanel trips;
    private AdminCardPanel adminCards;
    private PassengerPanel passengers;
    private MonitorPanel monitor;

    /** {@code onLogin} mở form đăng nhập, {@code onLogout} rời màn hình này. */
    public MainPanel(AppContext app, Role role, boolean offline, Runnable onLogin, Runnable onLogout) {
        super(new BorderLayout());
        this.app = app;
        this.role = role;
        this.offline = offline;
        setBackground(UiTheme.BG_CANVAS);
        content.setOpaque(false);

        JPanel account = accountBox(onLogin, onLogout);
        if (role == Role.PASSENGER) {
            PortalPanel portal = new PortalPanel(app);
            addScreen(Navigator.PORTAL, "Số dư, chuyến đi, giao dịch và vé tháng của bạn", portal, portal::load, false);
        } else {
            nav = new SideNav("VietBus Card", role.label, this::showScreen);
            buildScreens();
            nav.setFooter(account);
            add(nav, BorderLayout.WEST);
        }

        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        JPanel titles = new JPanel(new BorderLayout(0, 2));
        titles.setOpaque(false);
        titles.add(title, BorderLayout.NORTH);
        titles.add(subtitle, BorderLayout.SOUTH);
        head.add(titles, BorderLayout.CENTER);
        if (nav == null) {
            head.add(account, BorderLayout.EAST); // hành khách không có thanh bên
        }
        JPanel north = new JPanel();
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setBackground(Color.WHITE);
        north.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE));
        north.add(head);
        if (role.isStaff()) {
            slotBar = new CardSlotPanel(app.slots); // hành khách không dùng đầu đọc thẻ
            north.add(slotBar);
        }
        JPanel problemRow = new JPanel(new BorderLayout());
        problemRow.setOpaque(false);
        problemRow.setBorder(BorderFactory.createEmptyBorder(0, 20, 10, 20));
        problemRow.add(problem);
        problem.setVisible(false);
        north.add(problemRow);
        for (Component c : north.getComponents()) {
            ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(north, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);

        app.queue.addListener(() -> SwingUtilities.invokeLater(this::showQueue));
        if (monitor != null) {
            app.slots.setApduLogger(monitor::appendLog);
        }
        if (role.isStaff()) {
            showRoutes(app.routes.cached());
            Async.net(this, app.routes::refreshOrCached, this::showRoutes);
        }
        showScreen(screens.keySet().iterator().next());
        showQueue();
    }

    private void buildScreens() {
        boolean admin = role == Role.ADMIN;
        if (admin) {
            DashboardPanel dashboard = new DashboardPanel(app, navigator);
            addScreen(Navigator.DASHBOARD, "Tình hình hôm nay và những việc cần chú ý", dashboard, dashboard::load,
                    false);

            nav.group("Vận hành");
            passengers = new PassengerPanel(app, navigator);
            addScreen(Navigator.PASSENGERS, "Đăng ký hành khách, tra cứu thẻ và đổi trạng thái thẻ không cần cắm thẻ",
                    passengers, passengers::load, false);
            adminCards = new AdminCardPanel(app, navigator);
            addScreen(Navigator.CARD_IN_SLOT, "Phát hành thẻ trắng, cấp lại thẻ và bảo trì thẻ đang ở trong khe",
                    adminCards, adminCards::loadPassengers, true);
            SecurityPanel security = new SecurityPanel(app);
            addScreen(Navigator.SECURITY, "Giao dịch bất thường cần xem xét và danh sách đen thẻ", security,
                    security::load, false);

            nav.group("Dữ liệu");
            reports = new ReportPanel(app);
            addScreen(Navigator.REPORTS, "Lượt khách và doanh thu theo tuyến, theo ngày", reports, reports::load,
                    false);
            trips = new TripPanel(app);
            addScreen(Navigator.TRIPS, "Lịch sử chuyến đi đã đối soát ở Backend", trips, trips::load, false);

            nav.group("Cấu hình");
            RoutePanel routes = new RoutePanel(app, () -> showRoutes(app.routes.cached()));
            addScreen(Navigator.ROUTES, "Tuyến, trạm và bảng giá vé", routes, routes::load, false);
            AccountPanel accounts = new AccountPanel(app);
            addScreen(Navigator.ACCOUNTS, "Tài khoản nhân viên, máy bán vé và máy quẹt", accounts, accounts::load,
                    false);

            nav.group("Hệ thống");
            AuditPanel audit = new AuditPanel(app);
            addScreen(Navigator.AUDIT, "Ai đã làm gì, lúc nào", audit, audit::load, false);
            addMonitor();

            nav.group("Mô phỏng thiết bị");
        } else {
            nav.group("Làm việc");
        }
        if (admin || role == Role.KIOSK) {
            kiosk = new KioskPanel(app);
            addScreen(Navigator.KIOSK, "Nạp tiền, mua vé tháng, xem và sửa hồ sơ, đổi PIN", kiosk, () -> { }, true);
        }
        if (admin || role == Role.TERMINAL) {
            terminal = new TerminalPanel(app);
            addScreen(Navigator.TERMINAL, "Quẹt lên và xuống xe, không cần PIN", terminal, () -> { }, true);
        }
        if (!admin) {
            nav.group("Hệ thống");
            addMonitor();
        }
    }

    private void addMonitor() {
        monitor = new MonitorPanel(app);
        addScreen(Navigator.MONITOR, "Giao dịch chờ gửi lên Backend và nhật ký APDU với thẻ", monitor,
                monitor::refresh, true);
    }

    private void addScreen(String name, String description, Component panel, Runnable loader, boolean needsCard) {
        screens.put(name, new Screen(name, description, panel, loader, needsCard));
        content.add(panel, name);
        if (nav != null) {
            nav.item(name);
        }
    }

    /** Hiện màn hình {@code name} và tải dữ liệu của nó. */
    void showScreen(String name) {
        Screen s = screens.get(name);
        if (s == null) {
            return;
        }
        current = name;
        cards.show(content, name);
        title.setText(s.title());
        subtitle.setText(s.subtitle());
        if (slotBar != null) {
            slotBar.setVisible(s.needsCard());
        }
        if (nav != null) {
            nav.select(name);
        }
        s.loader().run();
    }

    private void reload() {
        if (current != null) {
            screens.get(current).loader().run();
        }
    }

    // ------------------------------------------------------------------ cho test và công cụ chụp màn hình

    /** Tên các màn hình theo thứ tự trên thanh bên. */
    List<String> screenTitles() {
        return new ArrayList<>(screens.keySet());
    }

    /** Panel của màn hình {@code name}, hoặc null nếu vai trò này không có. */
    Container screen(String name) {
        Screen s = screens.get(name);
        return s == null ? null : (Container) s.panel();
    }

    String current() {
        return current;
    }

    KioskPanel kiosk() {
        return kiosk;
    }

    TerminalPanel terminal() {
        return terminal;
    }

    // ------------------------------------------------------------------ tài khoản, kết nối, hàng đợi

    private JPanel accountBox(Runnable onLogin, Runnable onLogout) {
        who.setFont(UiTheme.font(Font.BOLD, 13));
        status.setFont(UiTheme.font(Font.BOLD, 12));
        queueStatus.setFont(UiTheme.font(Font.PLAIN, 12));
        JButton sync = small(UiTheme.button("Đồng bộ ngay", () -> {
            app.sync.runSoon();
            reload();
        }));
        sync.setToolTipText("Gửi giao dịch đang chờ lên Backend và tải lại màn hình này");
        JButton password = small(offline ? UiTheme.button("Đăng nhập", onLogin) : UiTheme.button("Đổi mật khẩu",
                () -> PasswordFlow.run(this, app, null, changed -> { })));

        JPanel box = new JPanel(new BorderLayout(0, 8));
        box.setOpaque(false);
        JPanel lines = new JPanel(new GridLayout(0, 1, 0, 2));
        lines.setOpaque(false);
        lines.add(who);
        lines.add(status);
        if (role.isStaff()) {
            lines.add(queueStatus); // hàng đợi giao dịch là việc của máy bán vé và máy quẹt
        }
        box.add(lines, BorderLayout.CENTER);
        JPanel account = new JPanel(new GridLayout(1, 0, 6, 0));
        account.setOpaque(false);
        account.add(password);
        if (!offline) {
            account.add(small(UiTheme.button("Đăng xuất", onLogout)));
        }
        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 6));
        actions.setOpaque(false);
        if (role.isStaff()) {
            actions.add(sync); // một dòng riêng để các nút đủ chỗ cho chữ trong thanh bên hẹp
        }
        actions.add(account);
        box.add(actions, BorderLayout.SOUTH);
        if (role.isStaff()) {
            box.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER_SUBTLE),
                    BorderFactory.createEmptyBorder(12, 14, 14, 14)));
        }
        return box;
    }

    private static JButton small(JButton b) {
        b.setFont(UiTheme.font(Font.BOLD, 11));
        b.setMargin(new Insets(4, 4, 4, 4));
        return b;
    }

    private void showRoutes(List<Route> routes) {
        if (kiosk != null) {
            kiosk.showRoutes(routes);
        }
        if (terminal != null) {
            terminal.showRoutes(routes);
        }
        if (reports != null) {
            reports.showRoutes(routes);
            trips.showRoutes(routes);
        }
    }

    /** Trên EDT, sau mỗi lần đồng bộ nền. */
    public void showState(BackgroundSync.State s) {
        var session = app.backend.getSession();
        who.setText(offline ? "Ngoại tuyến" : session == null ? role.label : session.displayName());
        who.setToolTipText(role.label);
        boolean good = s.online() && s.loggedIn();
        status.setText(!s.online() ? "Mất kết nối Backend" : !s.loggedIn() ? "Chưa đăng nhập" : "Đã kết nối Backend");
        status.setForeground(good ? UiTheme.SUCCESS : UiTheme.DANGER);
        status.setIcon(UiTheme.dot(status.getForeground()));
        problemText.setText(s.problem() == null ? " " : s.problem());
        problem.setVisible(s.problem() != null);
        showQueue();
    }

    private void showQueue() {
        if (!role.isStaff()) {
            return;
        }
        try {
            int pending = app.queue.size();
            int rejected = app.queue.rejected().size();
            queueStatus.setText("Chờ gửi: " + pending + " · Bị từ chối: " + rejected);
            queueStatus.setForeground(rejected > 0 ? UiTheme.DANGER : pending > 0 ? UiTheme.WARNING
                    : UiTheme.TEXT_MUTED);
            if (nav != null) {
                nav.badge(Navigator.MONITOR, rejected);
            }
        } catch (LocalStorageException e) {
            problemText.setText(e.getMessage());
            problem.setVisible(true);
        }
    }

    /** Điều hướng cho các màn hình con. */
    private final class Nav implements Navigator {

        @Override
        public void open(String screen) {
            showScreen(screen);
        }

        @Override
        public void search(String query) {
            showScreen(PASSENGERS);
            passengers.search(query);
        }

        @Override
        public void registerPassenger() {
            showScreen(PASSENGERS);
            passengers.startNew();
        }

        @Override
        public void issueFor(Passenger passenger) {
            showScreen(CARD_IN_SLOT);
            adminCards.prepareIssue(passenger);
        }

        @Override
        public void reissue(String oldCardId) {
            showScreen(CARD_IN_SLOT);
            adminCards.prepareReissue(oldCardId);
        }

        @Override
        public void badge(String screen, long count) {
            if (nav != null) {
                nav.badge(screen, count);
            }
        }
    }
}
