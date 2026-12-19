package com.buscard.desktop.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.common.CardConstants.CardState;
import com.buscard.common.CardConstants.Category;
import com.buscard.common.CardConstants.LockReason;
import com.buscard.common.CardConstants.PassType;
import com.buscard.common.CardConstants.RouteMode;
import com.buscard.common.CardInfo;
import com.buscard.desktop.net.Api.Route;
import com.buscard.desktop.net.Api.Station;
import com.buscard.desktop.service.Inputs;
import com.buscard.desktop.service.ServiceException;
import com.buscard.desktop.util.PhotoUtils;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UiLogicTest {

    @Test
    void axisStepsAreRoundAndCoverTheMaximum() {
        assertEquals(1, StackedBarChart.niceStep(0));
        assertEquals(250, StackedBarChart.niceStep(930));
        assertEquals(2_000_000, StackedBarChart.niceStep(6_900_000));
    }

    @Test
    void stationLinesAreParsedInOrder() {
        var s = RoutePanel.parseStations("101; A\n\n102 ; B c\n");
        assertEquals(2, s.size());
        assertEquals("B c", s.get(1).name());
        assertEquals(2, s.get(1).sequenceOrder());
        for (String bad : new String[] {"101; A", "x; A\n2; B", "1; A\n1; B", "0; A\n2; B", "101\n102"}) {
            assertThrows(ServiceException.class, () -> RoutePanel.parseStations(bad), bad);
        }
    }

    @Test
    void sideNavGroupsCollapseAndReopenWhenAnItemIsSelected() {
        var chosen = new java.util.ArrayList<String>();
        SideNav nav = new SideNav("VietBus Card", "Quản trị", chosen::add);
        nav.item("Tổng quan");
        nav.group("Vận hành");
        nav.item("Hành khách và thẻ");
        nav.item("An ninh");
        nav.group("Dữ liệu");
        nav.item("Báo cáo");
        javax.swing.JButton header = findButton(nav, "VẬN HÀNH");

        assertTrue(nav.isExpanded("Hành khách và thẻ"));
        header.doClick();
        assertFalse(nav.isExpanded("Hành khách và thẻ"));
        assertFalse(nav.isExpanded("An ninh"));
        assertTrue(nav.isExpanded("Báo cáo"), "chỉ nhóm được bấm bị thu gọn");
        assertTrue(nav.isExpanded("Tổng quan"), "mục ngoài nhóm luôn hiện");
        assertTrue(chosen.isEmpty(), "bấm tiêu đề nhóm không mở màn hình nào");

        nav.select("An ninh"); // vd. bấm từ Tổng quan
        assertTrue(nav.isExpanded("Hành khách và thẻ"));
        header.doClick();
        header.doClick();
        assertTrue(nav.isExpanded("An ninh"));
    }

    private static javax.swing.JButton findButton(java.awt.Container root, String text) {
        for (java.awt.Component c : root.getComponents()) {
            if (c instanceof javax.swing.JButton b && text.equals(b.getText())) {
                return b;
            }
            if (c instanceof java.awt.Container k) {
                javax.swing.JButton found = findButton(k, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Test
    void shortMoney() {
        assertEquals("6,9 tr", ReportPanel.shortMoney(6_900_000));
        assertEquals("560 k", ReportPanel.shortMoney(560_000));
    }

    @Test
    void photosFitBothTheCardAndTheBackend(@TempDir Path dir) throws Exception {
        BufferedImage noise = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        Random r = new Random(1);
        for (int y = 0; y < 800; y++) {
            for (int x = 0; x < 600; x++) {
                noise.setRGB(x, y, r.nextInt(0x1000000));
            }
        }
        File f = dir.resolve("noise.png").toFile();
        ImageIO.write(noise, "png", f);
        byte[] jpeg = PhotoUtils.preparePhotoForCard(f);
        assertTrue(jpeg.length <= 8192, String.valueOf(jpeg.length));
        assertTrue(PhotoUtils.bytesToImage(jpeg) != null);
    }

    private static CardInfo card(boolean onBoard, int tripRoute) {
        return new CardInfo(CardState.ACTIVE, LockReason.NONE, "VB26N00001", LocalDate.now().plusYears(1),
                Category.NORMAL, 50_000, PassType.NONE, 0, null, onBoard, tripRoute, onBoard ? 8601 : 0,
                onBoard ? LocalDateTime.now() : null, 3, 5, 0, false);
    }

    private static Route route(int id, RouteMode mode) {
        return new Route(id, String.valueOf(id), "Tuyến " + id, mode, 5_000, mode == RouteMode.DISTANCE ? 2_500 : 0,
                20_000, 250_000, List.of(new Station(1, 1, "A"), new Station(2, 2, "B")));
    }

    @Test
    void autoTapDirectionFollowsTheOpenTripOnThisRoute() {
        Route flat = route(1, RouteMode.FLAT);
        Route distance = route(86, RouteMode.DISTANCE);
        assertTrue(TerminalPanel.autoDirectionIsIn(flat, card(false, 0)), "đồng giá: luôn lên xe");
        assertTrue(TerminalPanel.autoDirectionIsIn(flat, card(true, 1)), "đồng giá: không có quẹt xuống");
        assertTrue(TerminalPanel.autoDirectionIsIn(distance, card(false, 0)), "chưa lên xe: lên xe");
        assertFalse(TerminalPanel.autoDirectionIsIn(distance, card(true, 86)), "đang đi tuyến này: xuống xe");
        assertTrue(TerminalPanel.autoDirectionIsIn(distance, card(true, 32)),
                "chuyến mở ở tuyến khác (quên quẹt xuống): lần này là lên xe");
    }

    @Test
    void datesAcceptVietnameseAndIsoFormats() {
        assertEquals(LocalDate.of(2003, 5, 15), Inputs.date("Ngày sinh", "15/05/2003"));
        assertEquals(LocalDate.of(2003, 5, 5), Inputs.date("Ngày sinh", "5/5/2003"));
        assertEquals(LocalDate.of(2003, 5, 15), Inputs.date("Ngày sinh", " 2003-05-15 "));
        assertEquals("05/01/2027", Inputs.formatDate(LocalDate.of(2027, 1, 5)));
        assertEquals("", Inputs.formatDate(null));
        for (String bad : new String[] {"31/02/2003", "15-05-2003", "2003/05/15", "abc", "15/13/2003"}) {
            assertThrows(ServiceException.class, () -> Inputs.date("Ngày sinh", bad), bad);
        }
    }
}
