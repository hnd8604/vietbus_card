package com.buscard.backend.service;

import com.buscard.backend.domain.CardEntity;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Khóa PIN theo thời gian: hết giờ chờ thì chủ thẻ tự mở khóa ở máy bán vé, giữ PIN cũ. Chip không có đồng hồ nên
 * thời gian do backend tính, kể từ lúc backend biết thẻ bị khóa; giờ của máy bán vé không được tin.
 *
 * <p>Mỗi lần khóa tiếp theo mà chưa nhập đúng PIN thì phải chờ lâu hơn; quá số bậc trong cấu hình thì chỉ admin mở
 * được. Nhờ vậy người nhặt được thẻ không thể chờ và dò PIN mãi.
 */
@Component
public class PinLockPolicy {

    private static final DateTimeFormatter AT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final List<Duration> waits;
    private final Clock clock;

    public PinLockPolicy(@Value("${buscard.pin-lock.waits:15m,1h,24h}") Duration[] waits, Clock clock) {
        this.waits = List.of(waits);
        this.clock = clock;
    }

    /** Bộ đếm báo chip đang khóa PIN. Báo lại cùng một lần khóa không làm tính giờ lại từ đầu. */
    void locked(CardEntity card) {
        if (card.getPinLockedAt() == null) {
            card.setPinLockedAt(clock.instant());
            card.setPinLockCount(card.getPinLockCount() + 1);
        }
    }

    /** Lần khóa này đã xong, nhưng bậc chờ còn giữ đến khi thẻ chứng minh PIN đúng ({@link #cleared}). */
    void released(CardEntity card) {
        card.setPinLockedAt(null);
    }

    /** Chủ thẻ đã nhập đúng PIN, hoặc admin đã xác minh chủ thẻ: lần khóa sau lại chờ từ bậc đầu. */
    void cleared(CardEntity card) {
        card.setPinLockedAt(null);
        card.setPinLockCount(0);
    }

    /** Từ chối nếu thẻ chưa được tự mở khóa PIN. */
    void requireWaited(CardEntity card) {
        if (card.getPinLockedAt() == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Máy bán vé chỉ được mở khóa PIN cho thẻ đang khóa do sai PIN");
        }
        Instant retryAt = retryAt(card);
        if (retryAt == null || clock.instant().isBefore(retryAt)) {
            throw new ApiException(HttpStatus.CONFLICT, "Chưa mở khóa PIN được: " + describe(card));
        }
    }

    /** Khi nào chủ thẻ làm gì được, để hiện cho hành khách và admin. */
    String describe(CardEntity card) {
        if (card.getPinLockedAt() == null) {
            return "mang thẻ đến máy bán vé để bắt đầu tính giờ chờ";
        }
        Instant retryAt = retryAt(card);
        return retryAt == null ? "thẻ đã bị khóa PIN nhiều lần liên tiếp, vui lòng đến quầy"
                : "tự mở khóa ở máy bán vé từ " + AT.format(LocalDateTime.ofInstant(
                        retryAt.plusMillis(59_999), clock.getZone())); // tròn lên phút, không hẹn sớm hơn giờ thật
    }

    /** Null nếu đã hết các bậc chờ: chỉ admin mở được. */
    private Instant retryAt(CardEntity card) {
        int step = Math.max(card.getPinLockCount(), 1);
        if (step > waits.size()) {
            return null;
        }
        return card.getPinLockedAt().plus(waits.get(step - 1));
    }
}
