package com.buscard.backend;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.backend.spec.MutableClock;
import com.buscard.backend.spec.SpecClockConfig;
import com.buscard.common.CardConstants;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

/** Đặc tả 2: khóa PIN theo thời gian, chủ thẻ tự mở ở máy bán vé sau 15 phút, 1 giờ, 24 giờ; sau đó chỉ admin mở. */
@Import(SpecClockConfig.class)
class PinLockApiTest extends ApiTestSupport {

    @Autowired
    private MutableClock clock;

    @AfterEach
    void resetClock() {
        clock.reset();
    }

    /** Đồng hồ nhảy cả ngày nên phiên đăng nhập cũ hết hạn: đăng nhập lại mỗi lần. */
    @Override
    protected String token(String user) throws Exception {
        return login(user, user + "123").expect(200).text("token");
    }

    private void reportPinLock(Card c) throws Exception {
        put(KIOSK, "/api/cards/" + c.id() + "/sync", Map.of("state", "LOCKED", "lockReason", "PIN")).expect(200);
    }

    private Reply unlock(String user, Card c) throws Exception {
        return sign(user, c.id(), CardConstants.INS_RESET_PIN_TRIES, new byte[0], null);
    }

    /** Khóa, kiểm tra ngay trước giờ hẹn vẫn bị từ chối, rồi mở khóa đúng giờ. */
    private void lockAndWait(Card c, Duration wait) throws Exception {
        reportPinLock(c);
        unlock(KIOSK, c).expect(409);
        clock.advance(wait.minusSeconds(30));
        reportPinLock(c); // cắm lại thẻ đang khóa không tính giờ lại từ đầu, cũng không tăng bậc
        unlock(KIOSK, c).expect(409);
        clock.advance(Duration.ofSeconds(31));
        unlock(KIOSK, c).expect(200);
    }

    private void unlocked(Card c) throws Exception {
        sync(KIOSK, c.id(), "ACTIVE").expect(200);
    }

    @Test
    void eachLockWaitsLongerAndTheFourthNeedsTheAdmin() throws Exception {
        Card c = activeCard();
        lockAndWait(c, Duration.ofMinutes(15));
        unlocked(c);
        lockAndWait(c, Duration.ofHours(1));
        unlocked(c);
        lockAndWait(c, Duration.ofHours(24));
        unlocked(c);

        reportPinLock(c);
        clock.advance(Duration.ofDays(1));
        assertTrue(unlock(KIOSK, c).expect(409).text("error").contains("đến quầy"));
        unlock(ADMIN, c).expect(200);
        unlocked(c);
        lockAndWait(c, Duration.ofMinutes(15)); // admin đã xác minh chủ thẻ: lại từ bậc đầu
    }

    @Test
    void aCorrectPinStartsOverFromTheShortestWait() throws Exception {
        Card c = activeCard();
        lockAndWait(c, Duration.ofMinutes(15));
        unlocked(c);
        asHolderOf(c, 0);
        holderSession = null;
        lockAndWait(c, Duration.ofMinutes(15));
    }

    @Test
    void oneWaitGivesOnlyOneUnlock() throws Exception {
        Card c = activeCard();
        lockAndWait(c, Duration.ofMinutes(15));
        unlock(KIOSK, c).expect(403);
        reportPinLock(c); // chip lại báo khóa: lần khóa mới, bậc 1 giờ
        clock.advance(Duration.ofMinutes(16));
        unlock(KIOSK, c).expect(409);
        clock.advance(Duration.ofMinutes(45));
        unlock(KIOSK, c).expect(200);
    }

    @Test
    void onlyPinLockedCardsThatAreOtherwiseAllowedCanBeUnlockedByTheKiosk() throws Exception {
        Card c = activeCard();
        unlock(KIOSK, c).expect(403);
        reportPinLock(c);
        clock.advance(Duration.ofMinutes(16));
        unlock(TERMINAL, c).expect(403);
        sign(KIOSK, c.id(), CardConstants.INS_UNBLOCK_PIN, new byte[] {4, '2', '4', '6', '8'}, null).expect(403);
        action(c.id(), "report-lost").expect(200);
        unlock(KIOSK, c).expect(409);
        action(c.id(), "cancel-lost").expect(200);
        action(c.id(), "lock").expect(200);
        unlock(KIOSK, c).expect(409);
        action(c.id(), "unlock").expect(200);
        unlock(KIOSK, c).expect(200);
    }

    @Test
    void theStatusReasonTellsWhenTheCardCanBeUnlocked() throws Exception {
        Card c = activeCard();
        clock.freezeAt(java.time.LocalDate.now().atTime(9, 0));
        reportPinLock(c);
        String reason = card(c.id()).text("statusReason");
        assertTrue(reason.contains("Nhập sai PIN") && reason.contains("09:15"), reason);
        assertTrue(unlock(KIOSK, c).expect(409).text("error").contains("09:15"));
    }
}
