package com.buscard.desktop.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.common.BusCardClient;
import com.buscard.common.CardConstants.Category;
import com.buscard.desktop.net.Api.Role;
import com.buscard.desktop.support.FakeBackend;
import com.buscard.desktop.support.FlakyProxy;
import com.buscard.desktop.support.SpecSupport;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/**
 * Kiểm tra không giao diện các màn hình: tab theo vai trò (vai trò API và D9), nút chỉ bật khi có thẻ chúng tác động được,
 * và không có lời gọi backend nào trên luồng EDT (BackendClient chặn; UI phải luôn phản hồi).
 */
class SpecPanelsTest extends SpecSupport {

    private static final Set<String> ADMIN_ONLY = Set.of("Tổng quan", "Hành khách và thẻ", "Thẻ đang cắm", "An ninh",
            "Báo cáo", "Chuyến đi", "Nhật ký hệ thống", "Tuyến và giá");

    private static void edt(Runnable r) {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeLater(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                error.set(t);
            } finally {
                done.countDown();
            }
        });
        try {
            assertTrue(done.await(4, TimeUnit.SECONDS), "the event dispatch thread is blocked");
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    private static <T> T onEdt(java.util.function.Supplier<T> s) {
        AtomicReference<T> out = new AtomicReference<>();
        edt(() -> out.set(s.get()));
        return out.get();
    }

    /** Sự kiện thẻ đến các panel qua invokeLater; chờ chúng đến. */
    private static void settle() {
        edt(() -> { });
        edt(() -> { });
    }

    private MainPanel main(Role role) {
        return onEdt(() -> new MainPanel(app, role, false, () -> { }, () -> { }));
    }

    private static List<String> titles(MainPanel main) {
        return main.screenTitles();
    }

    private static List<AbstractButton> buttons(Container root, String text) {
        List<AbstractButton> out = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (c instanceof AbstractButton b && text.equals(b.getText())) {
                out.add(b);
            }
            if (c instanceof Container k) {
                out.addAll(buttons(k, text));
            }
        }
        return out;
    }

    private static AbstractButton button(Container root, String text) {
        List<AbstractButton> b = buttons(root, text);
        assertEquals(1, b.size(), "button '" + text + "'");
        return b.get(0);
    }

    private static boolean enabled(Container root, String text) {
        return onEdt(() -> button(root, text).isEnabled());
    }

    /** Người vận hành bấm được: nút bật và nó cùng mọi khung chứa nó trong {@code root} đều đang hiện. */
    private static boolean usable(Container root, String text) {
        return onEdt(() -> {
            AbstractButton b = button(root, text);
            for (Component c = b; c != null && c != root; c = c.getParent()) {
                if (!c.isVisible()) {
                    return false;
                }
            }
            return b.isEnabled();
        });
    }

    // ------------------------------------------------------------------ tab theo vai trò

    @Test
    void eachRoleSeesOnlyItsScreens() {
        MainPanel a = main(Role.ADMIN);
        List<String> admin = onEdt(() -> titles(a));
        assertTrue(admin.containsAll(ADMIN_ONLY), admin.toString());
        assertTrue(admin.contains("Máy bán vé") && admin.contains("Máy quẹt trên xe"), admin.toString());

        MainPanel k = main(Role.KIOSK);
        List<String> kiosk = onEdt(() -> titles(k));
        assertTrue(kiosk.contains("Máy bán vé"));
        assertFalse(kiosk.contains("Máy quẹt trên xe"), kiosk.toString());
        assertTrue(kiosk.stream().noneMatch(ADMIN_ONLY::contains), kiosk.toString());

        MainPanel t0 = main(Role.TERMINAL);
        List<String> terminal = onEdt(() -> titles(t0));
        assertTrue(terminal.contains("Máy quẹt trên xe"));
        assertFalse(terminal.contains("Máy bán vé"), terminal.toString());
        assertTrue(terminal.stream().noneMatch(ADMIN_ONLY::contains), terminal.toString());
        MainPanel t = main(Role.TERMINAL);
        assertNull(t.kiosk());
        assertNotNull(t.terminal());
    }

    /** Đặc tả 1 và 11: Admin có tab tài khoản, máy bán vé mở tài khoản hành khách, hành khách chỉ thấy cổng của mình. */
    @Test
    void accountScreensFollowTheRole() throws Exception {
        MainPanel a = main(Role.ADMIN);
        assertTrue(onEdt(() -> titles(a)).contains("Tài khoản"));
        MainPanel k = main(Role.KIOSK);
        assertFalse(onEdt(() -> titles(k)).contains("Tài khoản"));
        assertFalse(enabled(k.kiosk(), "Tạo tài khoản"), "chưa có thẻ, chưa nhập PIN");
        assertFalse(enabled(k.kiosk(), "Đặt lại mật khẩu"));

        long pid = server.addPassenger("Trần Thị Cổng", Category.NORMAL, null);
        var account = new FakeBackend.Account("hk.cong", "HanhKhach#1", "PASSENGER");
        account.passengerId = pid;
        server.accounts.put("hk.cong", account);
        app.backend.login("hk.cong", "HanhKhach#1");
        MainPanel p = main(Role.PASSENGER);
        assertEquals(List.of("Thẻ của tôi"), onEdt(() -> titles(p)));
        assertNull(p.kiosk());
        assertNull(p.terminal());
        assertTrue(onEdt(() -> buttons(p, "Đổi mật khẩu").size() == 1));
        assertNull(onEdt(() -> first(p, CardSlotPanel.class)), "hành khách không dùng đầu đọc thẻ");
        for (int i = 0; i < 100 && Async.isBusy(); i++) {
            Thread.sleep(20);
        }
        settle();
        assertTrue(onEdt(() -> labels(p).stream().anyMatch(t -> t.contains("Xin chào, Trần Thị Cổng"))));
    }

    private static List<String> labels(Container root) {
        List<String> out = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel l && l.getText() != null) {
                out.add(l.getText());
            }
            if (c instanceof Container k) {
                out.addAll(labels(k));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ nút đi theo thẻ

    @Test
    void terminalButtonsNeedACardAndTapOutOnlyOnDistanceRoutes() {
        issued("BC01", Category.NORMAL, 50_000);
        app.slots.eject();
        MainPanel m = main(Role.TERMINAL);
        TerminalPanel t = m.terminal();
        settle();
        assertFalse(enabled(t, "QUẸT LÊN XE"), "no card");
        assertFalse(enabled(t, "QUẸT XUỐNG XE"));
        app.slots.insertSavedSimulatedCard("BC01");
        settle();
        assertTrue(enabled(t, "QUẸT LÊN XE"));
        @SuppressWarnings("unchecked")
        JComboBox<Object> routes = onEdt(() -> (JComboBox<Object>) firstCombo(t));
        int flat = -1;
        int distance = -1;
        for (int i = 0; i < routes.getItemCount(); i++) {
            String name = routes.getItemAt(i).toString();
            if (name.startsWith("Tuyến 01")) {
                flat = i;
            }
            if (name.startsWith("Tuyến 86")) {
                distance = i;
            }
        }
        int f = flat;
        int d = distance;
        edt(() -> routes.setSelectedIndex(f));
        assertFalse(enabled(t, "QUẸT XUỐNG XE"), "FLAT routes have no tap-out");
        edt(() -> routes.setSelectedIndex(d));
        assertTrue(enabled(t, "QUẸT XUỐNG XE"));
        app.slots.eject();
        settle();
        assertFalse(enabled(t, "QUẸT LÊN XE"), "card removed");
    }

    private static JComboBox<?> firstCombo(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JComboBox<?> b) {
                return b;
            }
            if (c instanceof Container k) {
                JComboBox<?> b = firstCombo(k);
                if (b != null) {
                    return b;
                }
            }
        }
        return null;
    }

    @Test
    void kioskAsksForTheFirstPinChangeBeforeAnythingNeedingAPin() {
        MainPanel m = main(Role.KIOSK);
        KioskPanel k = m.kiosk();
        String[] needPin = {"Nạp tiền vào thẻ", "Mua / gia hạn vé tháng", "Nhập PIN để xem hồ sơ",
            "Nhập PIN để xem lịch sử", "Nhập PIN để mở"};
        BusCardClient card = issuedWithCounterPin("BC01", Category.NORMAL);
        app.slots.refreshCardInfo();
        settle();
        for (String b : needPin) {
            assertFalse(enabled(k, b), "PIN quầy cấp chưa đổi: " + b);
        }
        assertTrue(enabled(k, "Đổi mã PIN do quầy cấp"));
        assertTrue(onEdt(() -> visibleLabel(k, "mã PIN do quầy cấp")));

        app.kiosk.changePin(card, ISSUED_PIN, PIN);
        app.slots.refreshCardInfo();
        settle();
        for (String b : needPin) {
            assertTrue(enabled(k, b), "đã đổi PIN: " + b);
        }
        assertTrue(enabled(k, "Đổi mã PIN"));
        assertFalse(onEdt(() -> visibleLabel(k, "mã PIN do quầy cấp")));
    }

    /** Có nhãn đang hiện (cả nhãn và khung chứa nó trong {@code root}) chứa {@code part}. */
    private static boolean visibleLabel(Container root, String part) {
        for (Component c : root.getComponents()) {
            if (!c.isVisible()) {
                continue;
            }
            if (c instanceof JLabel l && l.getText() != null && l.getText().contains(part)) {
                return true;
            }
            if (c instanceof Container k && visibleLabel(k, part)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void kioskMoneyButtonsOnlyForAnActiveCard() {
        MainPanel m = main(Role.KIOSK);
        KioskPanel k = m.kiosk();
        String[] money = {"Nạp tiền vào thẻ", "Mua / gia hạn vé tháng", "Đổi mã PIN", "Nhập PIN để xem hồ sơ"};
        blank("blank");
        settle();
        for (String b : money) {
            assertFalse(enabled(k, b), "blank card: " + b);
        }
        BusCardClient card = issued("BC01", Category.NORMAL, 50_000);
        app.slots.refreshCardInfo(); // những gì mọi thao tác panel làm sau lời gọi service
        settle();
        for (String b : money) {
            assertTrue(enabled(k, b), "active card: " + b);
        }
        assertFalse(enabled(k, "Lưu thay đổi"), "profile is locked until the PIN is entered");
        assertFalse(enabled(k, "Thay đổi thông tin"), "profile is locked until the PIN is entered");
        for (int i = 0; i < 5; i++) {
            try {
                app.kiosk.verifyPin(card, "0000");
            } catch (RuntimeException expected) {
                // được tính
            }
        }
        app.slots.refreshCardInfo();
        settle();
        for (String b : money) {
            assertFalse(enabled(k, b), "PIN-locked card: " + b);
        }
    }

    @Test
    void kioskProfileIsReadOnlyUntilChangeIsPressed() {
        MainPanel m = main(Role.KIOSK);
        KioskPanel k = m.kiosk();
        BusCardClient card = issued("BC01", Category.NORMAL, 0);
        app.kiosk.verifyPin(card, PIN); // những gì nút "Nhập PIN để xem hồ sơ" làm
        app.profiles.reload(card);
        app.slots.refreshCardInfo();
        settle();

        String name = app.workspace.profile().fullName();
        assertEquals(name, onEdt(() -> k.fullNameField().getText()), "PIN mở hồ sơ để xem");
        assertFalse(onEdt(() -> k.fullNameField().isEditable()), "xem thì không sửa được");
        assertFalse(enabled(k, "Nhập PIN để xem hồ sơ"), "hồ sơ đã mở");
        assertTrue(enabled(k, "Thay đổi thông tin"));
        assertFalse(onEdt(() -> button(k, "Lưu thay đổi").isVisible()));

        edt(k::onEditProfile);
        assertTrue(onEdt(() -> k.fullNameField().isEditable()), "bấm Thay đổi mới sửa được");
        assertTrue(enabled(k, "Lưu thay đổi"));
        assertTrue(enabled(k, "Hủy"));
        assertFalse(onEdt(() -> button(k, "Thay đổi thông tin").isVisible()));

        edt(() -> k.fullNameField().setText("Tên đang gõ dở"));
        app.slots.refreshCardInfo(); // sự kiện thẻ trong lúc sửa không được xóa chữ đang gõ
        settle();
        assertEquals("Tên đang gõ dở", onEdt(() -> k.fullNameField().getText()));

        edt(k::onCancelEdit);
        assertFalse(onEdt(() -> k.fullNameField().isEditable()), "hủy thì quay về chế độ xem");
        assertEquals(name, onEdt(() -> k.fullNameField().getText()), "hủy thì bỏ chữ đã gõ");
        assertEquals(name, app.workspace.profile().fullName(), "hủy không ghi gì lên thẻ");
        assertTrue(enabled(k, "Thay đổi thông tin"));
    }

    @Test
    void adminResetsWrongPinTriesOnlyWhenThereAreSome() {
        MainPanel m = main(Role.ADMIN);
        Container admin = onEdt(() -> m.screen("Thẻ đang cắm"));
        String reset = "Mở khóa PIN";
        BusCardClient card = issued("BC01", Category.NORMAL, 0);
        app.slots.refreshCardInfo();
        settle();
        assertFalse(usable(admin, reset), "chưa nhập sai lần nào");
        for (int i = 0; i < 5; i++) {
            try {
                app.kiosk.verifyPin(card, "0000");
            } catch (RuntimeException expected) {
                // được tính
            }
        }
        app.slots.refreshCardInfo();
        settle();
        assertTrue(usable(admin, reset), "thẻ bị khóa vì nhập sai PIN");
    }

    @Test
    void adminIssueButtonsOnlyForABlankCardAndMaintenanceOnlyForAnIssuedOne() {
        MainPanel m = main(Role.ADMIN);
        Container admin = onEdt(() -> m.screen("Thẻ đang cắm"));
        String issue = "Phát hành và kích hoạt";
        String reissue = "Cấp lại thẻ";
        blank("blank");
        settle();
        assertTrue(usable(admin, issue));
        assertFalse(usable(admin, "Thu hồi thẻ vĩnh viễn"));
        assertFalse(usable(admin, "Đặt lại PIN"));
        edt(() -> button(admin, "Thay thẻ mất hoặc hỏng").doClick());
        assertTrue(usable(admin, reissue), "thẻ trắng cấp lại được cho thẻ mất");
        edt(() -> button(admin, "Thẻ mới cho hành khách").doClick());
        assertTrue(usable(admin, issue));
        issued("BC01", Category.NORMAL, 0);
        app.slots.refreshCardInfo(); // những gì mọi thao tác panel làm sau lời gọi service
        settle();
        assertFalse(usable(admin, issue), "an issued card cannot be issued again");
        assertFalse(usable(admin, reissue));
        edt(() -> button(admin, "Thay thẻ mất hoặc hỏng").doClick());
        assertFalse(usable(admin, reissue), "an issued card cannot become a replacement");
        assertTrue(usable(admin, "Thu hồi thẻ vĩnh viễn"));
        app.admin.revoke("BC01", "thu hồi");
        app.admin.applyStatusToChip(app.slots.getClient());
        app.slots.refreshCardInfo();
        settle();
        for (String b : new String[] {"Thu hồi thẻ vĩnh viễn", "Gia hạn thẻ", "Đặt lại PIN",
            "Áp trạng thái Backend lên chip", issue, reissue}) {
            assertFalse(usable(admin, b), "revoked chip: " + b);
        }
    }

    /** Thanh khe thẻ chỉ ở màn hình làm việc với thẻ; Admin mở app vào Tổng quan, không phải màn hình cần thẻ. */
    @Test
    void cardSlotBarOnlyOnScreensThatUseTheCard() {
        MainPanel m = main(Role.ADMIN);
        assertEquals("Tổng quan", onEdt(m::current));
        CardSlotPanel bar = onEdt(() -> first(m, CardSlotPanel.class));
        assertNotNull(bar);
        for (String name : onEdt(m::screenTitles)) {
            edt(() -> m.showScreen(name));
            boolean needsCard = Set.of("Thẻ đang cắm", "Máy bán vé", "Máy quẹt trên xe", "Hàng đợi và APDU")
                    .contains(name);
            assertEquals(needsCard, onEdt(bar::isVisible), name);
        }
    }

    @Test
    void issueFormDoesNotPreselectAPassenger() {
        server.addPassenger("Người Thứ Nhất", Category.NORMAL, null);
        server.addPassenger("Người Thứ Hai", Category.STUDENT, null);
        MainPanel m = main(Role.ADMIN);
        blank("blank");
        edt(() -> m.showScreen("Thẻ đang cắm"));
        JComboBox<?> passengers = null;
        for (int i = 0; i < 250 && passengers == null; i++) { // danh sách tải trên luồng mạng, chờ tối đa 5 giây
            settle();
            passengers = onEdt(() -> passengerCombo(m.screen("Thẻ đang cắm")));
            if (passengers == null) {
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        assertNotNull(passengers, "danh sách hành khách chưa tải");
        JComboBox<?> box = passengers;
        assertTrue(onEdt(box::getItemCount) >= 2, "danh sách đã tải");
        assertEquals(-1, (int) onEdt(box::getSelectedIndex),
                "không tự chọn ai: phát hành nhầm cho người đầu danh sách là lỗi khó gỡ");
    }

    private static JComboBox<?> passengerCombo(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JComboBox<?> box && box.getItemCount() > 0
                    && box.getItemAt(0) instanceof com.buscard.desktop.net.Api.Passenger) {
                return box;
            }
            if (c instanceof Container k) {
                JComboBox<?> found = passengerCombo(k);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static <T> T first(Container root, Class<T> type) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) {
                return type.cast(c);
            }
            if (c instanceof Container k) {
                T found = first(k, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ không bao giờ chặn EDT vì backend

    @Test
    void screensStayResponsiveWhileTheBackendHangs() throws Exception {
        issued("BC01", Category.NORMAL, 50_000);
        app.slots.eject();
        try (FlakyProxy proxy = new FlakyProxy(server.url())) {
            app.backend.setBaseUrl(proxy.url());
            Thread edt = onEdt(Thread::currentThread);
            AtomicBoolean stop = new AtomicBoolean();
            Set<String> seen = new LinkedHashSet<>();
            Thread sampler = new Thread(() -> {
                while (!stop.get()) {
                    StackTraceElement[] st = edt.getStackTrace();
                    if (Arrays.stream(st).anyMatch(e -> e.getClassName().startsWith("com.buscard.desktop.net.Backend")
                            || e.getClassName().startsWith("java.net.http"))) {
                        seen.add(Arrays.stream(st).limit(25).map(String::valueOf)
                                .reduce("", (a, b) -> a + "\n  " + b));
                    }
                    Thread.onSpinWait();
                }
            }, "edt-sampler");
            sampler.setDaemon(true);
            sampler.start();
            proxy.hang();
            try {
                MainPanel m = main(Role.ADMIN);
                for (String name : onEdt(m::screenTitles)) {
                    edt(() -> m.showScreen(name));
                    Container tab = onEdt(() -> m.screen(name));
                    for (String text : new String[] {"Tìm", "Xem", "Làm mới", "Xem báo cáo", "Đồng bộ ngay"}) {
                        for (AbstractButton b : onEdt(() -> buttons(tab, text))) {
                            if (b instanceof JButton) {
                                edt(b::doClick);
                            }
                        }
                    }
                }
                app.slots.insertSavedSimulatedCard("BC01");
                settle();
                edt(() -> m.terminal().tap(true));
                edt(() -> { });
            } finally {
                stop.set(true);
                proxy.release();
                sampler.join(2_000);
            }
            assertTrue(seen.isEmpty(), "backend call on the EDT:" + String.join("\n", seen));
        }
    }
}
