package com.buscard.desktop.support;

import com.buscard.common.BusCardClient;
import com.buscard.common.CardConstants.Category;
import com.buscard.common.CardInfo;
import com.buscard.desktop.AppContext;
import com.buscard.desktop.net.Api.Route;
import com.buscard.desktop.net.Api.Station;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** Toàn bộ chồng service với backend HTTP giả và thẻ mô phỏng thật; dữ liệu đặt trong thư mục tạm. */
public abstract class DesktopTest {

    /** PIN hành khách tự đặt khi đổi PIN lần đầu. */
    protected static final String PIN = "123456";
    /** PIN quầy cấp lúc phát hành; hành khách phải đổi nó trước khi dùng ở máy bán vé. */
    protected static final String ISSUED_PIN = "000123";
    protected static final LocalDate TODAY = LocalDate.now();
    protected static final LocalDateTime NOW = LocalDateTime.now().withSecond(0).withNano(0);
    protected static final LocalDate EXPIRY = TODAY.plusYears(5);

    @TempDir
    protected Path dir;
    protected FakeBackend server;
    protected AppContext app;

    @BeforeEach
    void startStack() {
        server = new FakeBackend();
        app = new AppContext(server.url(), dir);
        login("admin");
        app.sync.runOnce();
    }

    @AfterEach
    void stopStack() {
        app.close();
        server.close();
    }

    protected void login(String user) {
        app.backend.login(user, user + "123");
    }

    /** Một thẻ trắng mới trong khe (thẻ trước bị rút ra). */
    protected BusCardClient blank(String slot) {
        app.slots.insertSavedSimulatedCard(slot);
        return app.slots.getClient();
    }

    protected BusCardClient issued(String cardId, Category category, long balance) {
        return issued(cardId, category, balance, null);
    }

    /** Thẻ vừa phát hành ở quầy với {@link #ISSUED_PIN}, hành khách chưa đổi PIN. */
    protected BusCardClient issuedWithCounterPin(String cardId, Category category) {
        long passenger = server.addPassenger("Hành khách " + cardId, category, null);
        BusCardClient client = blank(cardId);
        app.admin.issue(client, cardId, EXPIRY, passenger, ISSUED_PIN);
        return client;
    }

    /** Thẻ đã phát hành và hành khách đã đổi PIN do quầy cấp thành {@link #PIN}. */
    protected BusCardClient issued(String cardId, Category category, long balance, byte[] photo) {
        long passenger = server.addPassenger("Hành khách " + cardId, category, photo);
        BusCardClient client = blank(cardId);
        app.admin.issue(client, cardId, EXPIRY, passenger, ISSUED_PIN);
        app.kiosk.changePin(client, ISSUED_PIN, PIN);
        if (balance > 0) {
            app.kiosk.topUp(client, String.valueOf(balance), PIN, NOW);
        }
        return client;
    }

    protected Route route(int id) {
        return app.routes.find(id);
    }

    protected Station station(int routeId, int index) {
        return route(routeId).stations().get(index);
    }

    protected CardInfo info() {
        return app.slots.getClient().getInfo();
    }
}
