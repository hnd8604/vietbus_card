package com.buscard.backend.service;

import com.buscard.backend.domain.CardIdCounterEntity;
import com.buscard.backend.domain.PassengerEntity;
import com.buscard.backend.repo.CardIdCounterRepository;
import com.buscard.backend.repo.CardRepository;
import com.buscard.backend.repo.PassengerRepository;
import com.buscard.common.CardIds;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Cấp mã thẻ tự sinh theo thứ tự: {@code VB} + năm + chữ cái đối tượng + số thứ tự trong năm (xem {@link CardIds}).
 * Mỗi số chỉ được cấp một lần, kể cả khi lần phát hành dùng nó không xong, nên dãy số có thể có khoảng trống.
 */
@Service
public class CardIdService {

    private final CardIdCounterRepository counters;
    private final CardRepository cards;
    private final PassengerRepository passengers;
    private final AuditService audit;
    private final Clock clock;

    public CardIdService(CardIdCounterRepository counters, CardRepository cards, PassengerRepository passengers,
                         AuditService audit, Clock clock) {
        this.counters = counters;
        this.cards = cards;
        this.passengers = passengers;
        this.audit = audit;
        this.clock = clock;
    }

    /**
     * Giữ chỗ mã thẻ kế tiếp cho hành khách (đối tượng lấy theo hồ sơ hiện tại). Đồng bộ trong tiến trình để
     * lần tạo bộ đếm đầu tiên của một năm không bị hai luồng làm cùng lúc; dòng bộ đếm đã có thì còn được khóa ở CSDL.
     */
    public synchronized String allocate(long passengerId) {
        return audit.audited("CARD_ID_ALLOCATE", null, id -> id + " cho hành khách " + passengerId, () -> {
            PassengerEntity owner = passengers.findById(passengerId).orElseThrow(
                    () -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy hành khách: " + passengerId));
            int year = LocalDate.now(clock).getYear();
            CardIdCounterEntity counter = counters.findForUpdate(year)
                    .orElseGet(() -> new CardIdCounterEntity(year, highestExisting(year)));
            String id;
            int next = counter.getLastSequence();
            do {
                next++;
                id = CardIds.format(year, owner.getCategory(), next);
            } while (cards.existsById(id));
            counter.setLastSequence(next);
            counters.save(counter);
            return id;
        });
    }

    /** Số thứ tự lớn nhất trong các mã tự sinh của năm đã có trên hệ thống (khi chưa có bộ đếm). */
    private int highestExisting(int year) {
        return cards.findCardIdsStartingWith(CardIds.yearPrefix(year)).stream()
                .map(CardIds::parse)
                .flatMap(Optional::stream)
                .filter(p -> p.year() == year)
                .mapToInt(CardIds.Parts::sequence)
                .max().orElse(0);
    }
}
