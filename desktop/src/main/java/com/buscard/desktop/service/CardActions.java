package com.buscard.desktop.service;

import com.buscard.desktop.net.Api.Card;
import java.util.EnumSet;
import java.util.Set;

/**
 * Thao tác quản trị hợp lệ với một thẻ theo trạng thái Backend đang giữ, khớp với các điều kiện của
 * {@code CardService} ở Backend. Màn hình chỉ hiện những nút này để người vận hành không bấm vào thao tác chắc chắn bị
 * từ chối.
 */
public final class CardActions {

    /** Thao tác trên một thẻ không cần cắm thẻ. */
    public enum Action {
        LOCK, UNLOCK, REPORT_LOST, CANCEL_LOST, REISSUE, LINK_PASSENGER, REVOKE
    }

    private CardActions() {
    }

    /** Thẻ đã thu hồi hoặc đã được thay: không còn thao tác nào. */
    public static boolean terminal(Card card) {
        return "REVOKED".equals(card.status()) || "REPLACED".equals(card.status());
    }

    public static Set<Action> available(Card card) {
        Set<Action> out = EnumSet.noneOf(Action.class);
        if (terminal(card)) {
            return out;
        }
        String admin = card.adminStatus();
        if ("NORMAL".equals(admin)) {
            out.add(Action.LOCK);
        }
        if ("LOCKED".equals(admin)) {
            out.add(Action.UNLOCK);
        }
        out.add("LOST".equals(admin) ? Action.CANCEL_LOST : Action.REPORT_LOST);
        // Backend chỉ cấp lại thẻ đã gắn hành khách; thẻ chưa gắn thì gắn trước.
        out.add(card.passengerId() == null ? Action.LINK_PASSENGER : Action.REISSUE);
        out.add(Action.REVOKE);
        return out;
    }
}
