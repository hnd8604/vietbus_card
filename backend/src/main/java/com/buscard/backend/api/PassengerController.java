package com.buscard.backend.api;

import com.buscard.backend.domain.CardEntity;
import com.buscard.backend.domain.CardStatus;
import com.buscard.backend.domain.PassengerEntity;
import com.buscard.backend.service.ApiException;
import com.buscard.backend.service.CardService;
import com.buscard.backend.service.PassengerService;
import com.buscard.common.CardConstants.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/passengers")
public class PassengerController {

    private final PassengerService passengers;
    private final CardService cards;

    public PassengerController(PassengerService passengers, CardService cards) {
        this.passengers = passengers;
        this.cards = cards;
    }

    private PassengerDto dto(PassengerEntity p) {
        return dto(p, cards.currentCards(List.of(p.getId())).get(p.getId()));
    }

    private PassengerDto dto(PassengerEntity p, CardEntity card) {
        return new PassengerDto(p.getId(), p.getFullName(), p.getDateOfBirth(), p.getPhone(), p.getCategory(),
                p.isHasPhoto(), card != null, card == null ? null : card.getCardId(),
                card == null ? null : cards.statusOf(card), Times.local(p.getCreatedAt()),
                Times.local(p.getUpdatedAt()));
    }

    public record PassengerRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotNull @Past LocalDate dateOfBirth,
            @NotBlank @Pattern(regexp = "\\+?[0-9][0-9 .-]{7,13}", message = "số điện thoại không hợp lệ") String phone,
            Category category) {
    }

    /**
     * {@code cardIssued}: hành khách đang có thẻ (chưa thu hồi, chưa bị thay thế); khi đó {@code cardId} và
     * {@code cardStatus} là của thẻ đó, nếu không thì null.
     */
    public record PassengerDto(Long id, String fullName, LocalDate dateOfBirth, String phone, Category category,
                               boolean hasPhoto, boolean cardIssued, String cardId, CardStatus cardStatus,
                               LocalDateTime createdAt, LocalDateTime updatedAt) {
    }

    public record PhotoDto(@NotBlank String photoBase64) {
    }

    @PostMapping
    public PassengerDto create(@Validated @RequestBody PassengerRequest req) {
        return dto(passengers.create(req.fullName(), req.dateOfBirth(), req.phone(), req.category()));
    }

    @PutMapping("/{id}")
    public PassengerDto update(@PathVariable long id, @Validated @RequestBody PassengerRequest req) {
        return dto(passengers.update(id, req.fullName(), req.dateOfBirth(), req.phone(), req.category()));
    }

    @GetMapping
    public Page<PassengerDto> list(@RequestParam(required = false) String q,
                                   @RequestParam(required = false) Boolean issued,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "50") int size) {
        org.springframework.data.domain.Page<PassengerEntity> found = passengers.search(q, issued, page, size);
        Map<Long, CardEntity> current = cards.currentCards(
                found.getContent().stream().map(PassengerEntity::getId).toList());
        return Page.of(found, p -> dto(p, current.get(p.getId())));
    }

    @GetMapping("/{id}")
    public PassengerDto get(@PathVariable long id) {
        return dto(passengers.get(id));
    }

    @PutMapping("/{id}/photo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPhoto(@PathVariable long id, @Validated @RequestBody PhotoDto req) {
        byte[] jpeg;
        try {
            jpeg = Base64.getDecoder().decode(req.photoBase64());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "photoBase64: base64 không hợp lệ");
        }
        passengers.setPhoto(id, jpeg);
    }

    @GetMapping("/{id}/photo")
    public PhotoDto getPhoto(@PathVariable long id) {
        return new PhotoDto(Base64.getEncoder().encodeToString(passengers.getPhoto(id)));
    }
}
