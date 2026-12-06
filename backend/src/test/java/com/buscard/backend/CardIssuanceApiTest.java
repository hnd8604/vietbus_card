package com.buscard.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.common.CardConstants;
import com.buscard.common.CardConstants.Category;
import com.buscard.common.CardIds;
import com.buscard.common.RsaKeys;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Đặc tả 1: mã thẻ tự sinh theo thứ tự và đọc được ý nghĩa, biết hành khách đã được cấp thẻ hay chưa, và admin
 * đặt lại số lần nhập sai PIN (đặc tả 2).
 */
class CardIssuanceApiTest extends ApiTestSupport {

    private static final int YEAR = LocalDate.now().getYear();

    private Reply nextId(String user, long passengerId) throws Exception {
        return post(user, "/api/cards/next-id", Map.of("passengerId", passengerId));
    }

    /** Nội dung các dòng nhật ký thành công của một hành động. */
    private List<String> auditDetails(String action, String q) throws Exception {
        List<String> details = new ArrayList<>();
        for (JsonNode e : get(ADMIN, "/api/audit-logs?size=200&action=" + action + "&q=" + q).expect(200).at("items")) {
            if (e.path("success").asBoolean()) {
                details.add(e.path("detail").asText());
            }
        }
        return details;
    }

    private int sequenceOf(String cardId) {
        return CardIds.parse(cardId).orElseThrow().sequence();
    }

    // ------------------------------------------------------------------ mã thẻ tự sinh

    @Test
    void nextIdIsSequentialAndReadableLikeAStudentId() throws Exception {
        long student = newPassenger("Trần Thị Học", Category.STUDENT);
        long elder = newPassenger("Lê Văn Lão", Category.ELDERLY);

        Reply first = nextId(ADMIN, student).expect(200);
        String a = first.text("cardId");
        String b = nextId(ADMIN, elder).expect(200).text("cardId");

        assertEquals(new CardIds.Parts(YEAR, Category.STUDENT, sequenceOf(a)), CardIds.parse(a).orElseThrow());
        assertTrue(a.startsWith(CardIds.yearPrefix(YEAR) + "H"), a);
        assertTrue(b.startsWith(CardIds.yearPrefix(YEAR) + "C"), b);
        assertEquals(sequenceOf(a) + 1, sequenceOf(b), "số thứ tự đếm chung mọi đối tượng");
        assertEquals(CardIds.describe(a).orElseThrow(), first.text("description"));
        assertTrue(first.text("description").contains("Học sinh - Sinh viên"));
    }

    @Test
    void aReservedIdIsNeverHandedOutAgainAndExistingIdsAreSkipped() throws Exception {
        long p = newPassenger("Phạm Văn Bỏ Qua", Category.NORMAL);
        String reserved = nextId(ADMIN, p).expect(200).text("cardId");
        // Ai đó đăng ký tay đúng mã kế tiếp: bộ đếm phải nhảy qua nó.
        String taken = CardIds.format(YEAR, Category.NORMAL, sequenceOf(reserved) + 1);
        post(ADMIN, "/api/cards", cardBody(taken, RsaKeys.toBase64(RsaKeys.generate1024().getPublic()),
                Category.NORMAL, null)).expect(200);

        String next = nextId(ADMIN, p).expect(200).text("cardId");
        assertEquals(sequenceOf(reserved) + 2, sequenceOf(next));
    }

    @Test
    void theAllocatedIdRegistersLikeAnyOther() throws Exception {
        long p = newPassenger("Võ Thị Đăng Ký", Category.DISABLED);
        String id = nextId(ADMIN, p).expect(200).text("cardId");
        post(ADMIN, "/api/cards", cardBody(id, RsaKeys.toBase64(RsaKeys.generate1024().getPublic()),
                Category.DISABLED, p)).expect(200);
        assertEquals(id, card(id).text("cardId"));
        assertTrue(auditDetails("CARD_ID_ALLOCATE", "").contains(id + " cho hành khách " + p));
    }

    @Test
    void onlyAdminAllocatesIdsAndThePassengerMustExist() throws Exception {
        long p = newPassenger("Đỗ Văn Quyền", Category.NORMAL);
        nextId(KIOSK, p).expect(403);
        nextId(TERMINAL, p).expect(403);
        nextId(ADMIN, 987_654_321L).expect(404);
        post(ADMIN, "/api/cards/next-id", Map.of()).expect(400);
    }

    // ------------------------------------------------------------------ đã cấp thẻ hay chưa

    @Test
    void aPassengerShowsWhetherACardWasIssuedAndWhichOne() throws Exception {
        long p = newPassenger("Nguyễn Chưa Có Thẻ", Category.NORMAL);
        Reply before = get(ADMIN, "/api/passengers/" + p).expect(200);
        assertFalse(before.at("cardIssued").asBoolean());
        assertTrue(before.at("cardId").isNull());

        Card card = new Card(newCardId(), RsaKeys.generate1024(), p);
        post(ADMIN, "/api/cards", cardBody(card.id(), card.publicKey(), Category.NORMAL, p)).expect(200);
        Reply issued = get(ADMIN, "/api/passengers/" + p).expect(200);
        assertTrue(issued.at("cardIssued").asBoolean());
        assertEquals(card.id(), issued.text("cardId"));
        assertEquals("NOT_ACTIVATED", issued.text("cardStatus"));

        activate(card.id());
        action(card.id(), "report-lost").expect(200);
        Reply lost = get(ADMIN, "/api/passengers/" + p).expect(200);
        assertTrue(lost.at("cardIssued").asBoolean(), "thẻ báo mất vẫn là thẻ đã cấp, chờ cấp lại");
        assertEquals("LOST", lost.text("cardStatus"));

        action(card.id(), "revoke").expect(200);
        Reply revoked = get(ADMIN, "/api/passengers/" + p).expect(200);
        assertFalse(revoked.at("cardIssued").asBoolean(), "thẻ đã thu hồi thì hành khách coi như chưa có thẻ");
        assertTrue(revoked.at("cardStatus").isNull());
    }

    @Test
    void theListCanBeFilteredByIssuedOrNot() throws Exception {
        String tag = "Lọc" + System.nanoTime();
        long without = newPassenger(tag + " Không", Category.NORMAL);
        long with = newPassenger(tag + " Có", Category.NORMAL);
        post(ADMIN, "/api/cards", cardBody(newCardId(), RsaKeys.toBase64(RsaKeys.generate1024().getPublic()),
                Category.NORMAL, with)).expect(200);

        JsonNode all = get(ADMIN, "/api/passengers?q=" + tag).expect(200).at("items");
        assertEquals(2, all.size());
        JsonNode issued = get(ADMIN, "/api/passengers?q=" + tag + "&issued=true").expect(200).at("items");
        assertEquals(1, issued.size());
        assertEquals(with, issued.get(0).path("id").asLong());
        assertTrue(issued.get(0).path("cardIssued").asBoolean());
        JsonNode notIssued = get(ADMIN, "/api/passengers?q=" + tag + "&issued=false").expect(200).at("items");
        assertEquals(1, notIssued.size());
        assertEquals(without, notIssued.get(0).path("id").asLong());
        assertFalse(notIssued.get(0).path("cardIssued").asBoolean());
    }

    // ------------------------------------------------------------------ đặt lại số lần nhập sai PIN

    @Test
    void onlyAdminSignsResetPinTriesWithAnEmptyPayload() throws Exception {
        Card c = activeCard();
        sign(ADMIN, c.id(), CardConstants.INS_RESET_PIN_TRIES, new byte[0], null).expect(200);
        sign(ADMIN, c.id(), CardConstants.INS_RESET_PIN_TRIES, new byte[] {1}, null).expect(400);
        sign(KIOSK, c.id(), CardConstants.INS_RESET_PIN_TRIES, new byte[0], null).expect(403);
        sign(TERMINAL, c.id(), CardConstants.INS_RESET_PIN_TRIES, new byte[0], null).expect(403);
        assertTrue(auditDetails("ISSUER_SIGN", c.id()).contains("RESET_PIN_TRIES"));

        action(c.id(), "revoke").expect(200);
        sign(ADMIN, c.id(), CardConstants.INS_RESET_PIN_TRIES, new byte[0], null).expect(409);
    }
}
