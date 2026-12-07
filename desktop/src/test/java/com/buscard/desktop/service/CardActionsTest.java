package com.buscard.desktop.service;

import static com.buscard.desktop.service.CardActions.Action.CANCEL_LOST;
import static com.buscard.desktop.service.CardActions.Action.LINK_PASSENGER;
import static com.buscard.desktop.service.CardActions.Action.LOCK;
import static com.buscard.desktop.service.CardActions.Action.REISSUE;
import static com.buscard.desktop.service.CardActions.Action.REPORT_LOST;
import static com.buscard.desktop.service.CardActions.Action.REVOKE;
import static com.buscard.desktop.service.CardActions.Action.UNLOCK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.common.CardConstants.CardState;
import com.buscard.common.CardConstants.Category;
import com.buscard.desktop.net.Api.Card;
import java.time.LocalDate;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;

/**
 * Màn hình "Hành khách và thẻ" chỉ hiện thao tác Backend chấp nhận (CardService): khóa khi bình thường, mở khóa khi
 * admin khóa, hủy báo mất khi đang báo mất, cấp lại khi có chủ thẻ, không gì cả khi đã thu hồi hoặc đã thay.
 */
class CardActionsTest {

    private static Card card(String adminStatus, String status, Long passengerId) {
        return new Card("VB26T00001", passengerId, passengerId == null ? null : "Nguyễn Văn A", null,
                CardState.ACTIVE, null, adminStatus, status, null, Category.NORMAL, LocalDate.now().plusYears(5),
                0, null, null, null, 0, false, null, null, 0, null, null, null, false);
    }

    @Test
    void normalCardCanBeLockedReportedLostReissuedAndRevoked() {
        assertEquals(EnumSet.of(LOCK, REPORT_LOST, REISSUE, REVOKE),
                CardActions.available(card("NORMAL", "ACTIVE", 1L)));
        // Thẻ bị khóa trên chip vì nhập sai PIN vẫn là NORMAL ở Backend: khóa thêm được, không "mở khóa" ở đây.
        assertEquals(EnumSet.of(LOCK, REPORT_LOST, REISSUE, REVOKE),
                CardActions.available(card("NORMAL", "LOCKED", 1L)));
    }

    @Test
    void adminLockedCardIsUnlockedNotLockedAgain() {
        assertEquals(EnumSet.of(UNLOCK, REPORT_LOST, REISSUE, REVOKE),
                CardActions.available(card("LOCKED", "LOCKED", 1L)));
    }

    @Test
    void lostCardCanBeCancelledOrReplaced() {
        assertEquals(EnumSet.of(CANCEL_LOST, REISSUE, REVOKE), CardActions.available(card("LOST", "LOST", 1L)));
    }

    @Test
    void cardWithoutOwnerIsLinkedBeforeItCanBeReissued() {
        assertEquals(EnumSet.of(LOCK, REPORT_LOST, LINK_PASSENGER, REVOKE),
                CardActions.available(card("NORMAL", "ACTIVE", null)));
    }

    @Test
    void revokedOrReplacedCardsHaveNoActions() {
        assertTrue(CardActions.available(card("REVOKED", "REVOKED", 1L)).isEmpty());
        assertTrue(CardActions.available(card("REPLACED", "REPLACED", 1L)).isEmpty());
        assertTrue(CardActions.available(card("NORMAL", "REVOKED", 1L)).isEmpty(), "thu hồi trên chip");
    }
}
