package com.buscard.desktop.ui;

import com.buscard.common.CardConstants.Category;
import com.buscard.common.PassengerProfile;
import com.buscard.desktop.AppContext;
import com.buscard.desktop.net.Api.Card;
import com.buscard.desktop.net.Api.Page;
import com.buscard.desktop.net.Api.Passenger;
import com.buscard.desktop.service.CardActions;
import com.buscard.desktop.service.CardActions.Action;
import com.buscard.desktop.service.Errors;
import com.buscard.desktop.service.Inputs;
import com.buscard.desktop.service.Labels;
import com.buscard.desktop.service.Money;
import com.buscard.desktop.util.PhotoUtils;
import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;

/**
 * Hành khách và mọi thẻ đã phát hành, dạng danh sách bên trái và chi tiết bên phải. Thao tác trạng thái thẻ ở đây
 * không cần thẻ vật lý; chỉ những thao tác Backend chấp nhận với trạng thái hiện tại của thẻ mới được hiện.
 */
public final class PassengerPanel extends JPanel {

    /** Một quyết định trạng thái thẻ của {@code AdminService}. */
    private interface StatusChange {
        Card run(String cardId, String reason);
    }

    private static final String[] STATUSES = {"", "NOT_ACTIVATED", "ACTIVE", "EXPIRED", "LOCKED", "LOST", "REVOKED",
        "REPLACED"};
    /** Chuỗi tìm kiếm trông như mã thẻ (chữ rồi số, ví dụ VB26H00042) thì tìm trong danh sách thẻ. */
    private static final Pattern CARD_LIKE = Pattern.compile("(?i)[a-z]{1,4}\\d.*");
    private static final String LIST_PASSENGERS = "passengers";
    private static final String LIST_CARDS = "cards";
    private static final String D_EMPTY = "empty";
    private static final String D_PASSENGER = "passenger";
    private static final String D_CARD = "card";
    private static final String D_FORM = "form";

    private final AppContext app;
    private final Navigator nav;

    // Danh sách
    private final JTextField query = new JTextField(20);
    private final JToggleButton showPassengers = tab("Hành khách");
    private final JToggleButton showCards = tab("Thẻ");
    private final JComboBox<String> issued = new JComboBox<>(new String[] {"Tất cả", "Đã cấp thẻ", "Chưa cấp thẻ"});
    private final JComboBox<String> status = new JComboBox<>(STATUSES);
    private final CardLayout lists = new CardLayout();
    private final JPanel listView = new JPanel(lists);
    private final DataTable<Passenger> passengers = new DataTable<>(List.of(
            DataTable.number("Mã", 45, Passenger::id), DataTable.text("Họ tên", 190, Passenger::fullName),
            DataTable.text("Điện thoại", 105, Passenger::phone),
            DataTable.text("Đối tượng", 140, p -> p.category().label),
            DataTable.text("Thẻ", 190, PassengerPanel::cardColumn)));
    private final DataTable<Card> cards = new DataTable<>(List.of(
            DataTable.text("Mã thẻ", 120, Card::cardId), DataTable.text("Hành khách", 160, Card::passengerName),
            DataTable.text("Trạng thái", 100, PassengerPanel::statusColumn),
            DataTable.number("Số dư", 90, c -> Money.format(c.balance())),
            DataTable.text("Hạn thẻ", 90, Card::cardExpiry)));

    // Chi tiết
    private final CardLayout details = new CardLayout();
    private final JPanel detail = new JPanel(details);

    private final JLabel pName = UiTheme.heading(" ");
    private final JLabel pCategory = UiTheme.chip();
    private final PhotoBox pPhoto = new PhotoBox();
    private final JLabel pId = new JLabel();
    private final JLabel pDob = new JLabel();
    private final JLabel pPhone = new JLabel();
    private final JPanel pCards = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JButton pIssue = UiTheme.primary("Phát hành thẻ...", this::onIssue);
    private Passenger shownPassenger;

    private final JLabel cId = UiTheme.heading(" ");
    private final JLabel cStatus = UiTheme.chip();
    private final JButton cOwner = link("", this::onOpenOwner);
    private final JLabel cCategory = new JLabel();
    private final JLabel cBalance = new JLabel();
    private final JLabel cPass = new JLabel();
    private final JLabel cExpiry = new JLabel();
    private final JLabel cBlacklist = new JLabel();
    private final JLabel cNote = new JLabel();
    private final JLabel cNoActions = UiTheme.muted(" ");
    private final Map<Action, JButton> actions = new EnumMap<>(Action.class);
    private final JPanel dangerZone = new JPanel(new BorderLayout(0, 6));
    private Card shownCard;

    private final JLabel formTitle = UiTheme.heading("Đăng ký hành khách");
    private final JTextField fullName = new JTextField(16);
    private final JTextField dob = new JTextField(10);
    private final JTextField phone = new JTextField(10);
    private final JComboBox<Category> category = new JComboBox<>(Category.values());
    private final PhotoBox photo = new PhotoBox();
    private final JButton save = UiTheme.primary("Lưu hồ sơ", this::onSave);
    private Passenger editing;
    private byte[] newPhoto;

    public PassengerPanel(AppContext app, Navigator nav) {
        this.app = app;
        this.nav = nav;
        UiTheme.screen(this);
        passengers.paged(this::loadPassengers);
        cards.paged(this::loadCards);
        passengers.onSelect(p -> {
            if (p != null) {
                showPassenger(p);
            }
        });
        cards.onSelect(c -> {
            if (c != null) {
                showCard(c);
            }
        });
        category.setRenderer(AdminCardPanel.categoryRenderer());
        status.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focus) {
                return super.getListCellRendererComponent(list, "".equals(value) ? "Mọi trạng thái"
                        : Labels.code((String) value), index, selected, focus);
            }
        });
        query.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tên, số điện thoại hoặc mã thẻ");
        query.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        query.addActionListener(e -> reloadList());
        issued.addActionListener(e -> passengers.firstPage());
        status.addActionListener(e -> cards.firstPage());

        add(listCard(), BorderLayout.CENTER);
        JPanel side = UiTheme.createSectionCard(null, detailCard());
        side.setPreferredSize(new Dimension(370, 100));
        add(side, BorderLayout.EAST);
        showList(LIST_PASSENGERS);
        details.show(detail, D_EMPTY);
    }

    private static JToggleButton tab(String text) {
        JToggleButton b = new JToggleButton(text);
        b.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TAB);
        b.setFont(UiTheme.font(Font.BOLD, 13));
        return b;
    }

    /** Nút dạng liên kết, dùng cho tên hành khách trong chi tiết thẻ. */
    private static JButton link(String text, Runnable action) {
        JButton b = new JButton(text);
        b.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        b.setForeground(UiTheme.PRIMARY_DARK);
        b.setHorizontalAlignment(JButton.LEFT);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.addActionListener(e -> action.run());
        return b;
    }

    // ------------------------------------------------------------------ bố cục

    private JPanel listCard() {
        ButtonGroup g = new ButtonGroup();
        g.add(showPassengers);
        g.add(showCards);
        showPassengers.addActionListener(e -> showList(LIST_PASSENGERS));
        showCards.addActionListener(e -> showList(LIST_CARDS));
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabs.setOpaque(false);
        tabs.add(showPassengers);
        tabs.add(showCards);
        JPanel head = UiTheme.toolbar(UiTheme.primary("Đăng ký hành khách", this::startNew), tabs);

        JPanel north = new JPanel(new BorderLayout(0, 4));
        north.setOpaque(false);
        north.add(head, BorderLayout.NORTH);
        north.add(UiTheme.row(query, issued, status, UiTheme.button("Tìm", this::reloadList)), BorderLayout.CENTER);

        listView.setOpaque(false);
        listView.add(passengers, LIST_PASSENGERS);
        listView.add(cards, LIST_CARDS);
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.add(north, BorderLayout.NORTH);
        body.add(listView, BorderLayout.CENTER);
        return UiTheme.createSectionCard(null, body);
    }

    private JPanel detailCard() {
        detail.setOpaque(false);
        JLabel hint = new JLabel("<html><div style='text-align:center;width:260px'>Chọn một hành khách hoặc một "
                + "thẻ ở danh sách bên trái để xem chi tiết và thao tác.</div></html>");
        detail.add(UiTheme.emptyState("Chưa chọn", hint), D_EMPTY);
        detail.add(passengerDetail(), D_PASSENGER);
        detail.add(cardDetail(), D_CARD);
        detail.add(form(), D_FORM);
        return detail;
    }

    private static JPanel facts(Object... labelsAndValues) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 0, 3, 10);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < labelsAndValues.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0;
            c.weightx = 0;
            p.add(UiTheme.muted((String) labelsAndValues[i]), c);
            c.gridx = 1;
            c.weightx = 1;
            p.add((Component) labelsAndValues[i + 1], c);
        }
        return p;
    }

    private static JPanel section(String title, Component body) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(UiTheme.font(Font.BOLD, 13));
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(10, 0, 6, 0)));
        p.add(t, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private JPanel passengerDetail() {
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(pPhoto, BorderLayout.WEST);
        JPanel names = new JPanel(new BorderLayout(0, 8));
        names.setOpaque(false);
        names.add(pName, BorderLayout.NORTH);
        names.add(UiTheme.row(pCategory), BorderLayout.CENTER);
        names.add(facts("Mã:", pId, "Ngày sinh:", pDob, "Điện thoại:", pPhone), BorderLayout.SOUTH);
        head.add(names, BorderLayout.CENTER);

        pCards.setOpaque(false);
        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setOpaque(false);
        body.add(head, BorderLayout.NORTH);
        body.add(section("Thẻ", pCards), BorderLayout.CENTER);

        JPanel buttons = UiTheme.row(pIssue, UiTheme.button("Sửa hồ sơ", () -> edit(shownPassenger)));
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(body, BorderLayout.NORTH);
        p.add(buttons, BorderLayout.SOUTH);
        return p;
    }

    private JPanel cardDetail() {
        actions.put(Action.LOCK, UiTheme.button("Khóa", () -> onStatus("Khóa thẻ", app.admin::lock)));
        actions.put(Action.UNLOCK, UiTheme.button("Mở khóa", () -> onStatus("Mở khóa thẻ", app.admin::unlock)));
        actions.put(Action.REPORT_LOST, UiTheme.danger("Báo mất", () -> onStatus("Báo mất thẻ",
                app.admin::reportLost)));
        actions.put(Action.CANCEL_LOST, UiTheme.button("Hủy báo mất", () -> onStatus("Hủy báo mất thẻ",
                app.admin::cancelLost)));
        actions.put(Action.REISSUE, UiTheme.button("Cấp lại...", this::onReissue));
        actions.put(Action.LINK_PASSENGER, UiTheme.button("Gắn hành khách...", this::onLink));
        actions.put(Action.REVOKE, UiTheme.danger("Thu hồi", () -> onStatus("Thu hồi vĩnh viễn thẻ",
                app.admin::revoke)));

        JPanel head = new JPanel(new BorderLayout(0, 8));
        head.setOpaque(false);
        head.add(cId, BorderLayout.NORTH);
        head.add(UiTheme.row(cStatus), BorderLayout.CENTER);

        JPanel info = facts("Hành khách:", cOwner, "Đối tượng:", cCategory, "Số dư:", cBalance, "Vé tháng:", cPass,
                "Hạn thẻ:", cExpiry, "Danh sách đen:", cBlacklist, "Ghi chú:", cNote);
        JPanel common = UiTheme.row(actions.get(Action.LOCK), actions.get(Action.UNLOCK),
                actions.get(Action.REPORT_LOST), actions.get(Action.CANCEL_LOST), actions.get(Action.REISSUE),
                actions.get(Action.LINK_PASSENGER));
        JPanel actionBox = new JPanel(new BorderLayout(0, 4));
        actionBox.setOpaque(false);
        actionBox.add(common, BorderLayout.NORTH);
        actionBox.add(cNoActions, BorderLayout.CENTER);
        dangerZone.setOpaque(false);
        dangerZone.add(UiTheme.muted("Thu hồi không hoàn tác được."), BorderLayout.NORTH);
        dangerZone.add(UiTheme.row(actions.get(Action.REVOKE)), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setOpaque(false);
        body.add(head, BorderLayout.NORTH);
        body.add(section("Thông tin", info), BorderLayout.CENTER);
        body.add(section("Thao tác (không cần cắm thẻ)", actionBox), BorderLayout.SOUTH);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(body, BorderLayout.NORTH);
        p.add(dangerZone, BorderLayout.SOUTH);
        return p;
    }

    private JPanel form() {
        JPanel photoBox = new JPanel(new BorderLayout(0, 6));
        photoBox.setOpaque(false);
        photoBox.add(photo, BorderLayout.CENTER);
        photoBox.add(UiTheme.button("Chọn ảnh...", this::onPhoto), BorderLayout.SOUTH);
        dob.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "yyyy-mm-dd");
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(formTitle, BorderLayout.NORTH);
        JPanel fields = new JPanel(new BorderLayout(0, 8));
        fields.setOpaque(false);
        fields.add(UiTheme.form("Họ tên:", fullName, "Ngày sinh:", dob, "Điện thoại:", phone, "Đối tượng:", category),
                BorderLayout.NORTH);
        JPanel photoRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        photoRow.setOpaque(false);
        photoRow.add(photoBox);
        fields.add(photoRow, BorderLayout.CENTER);
        p.add(fields, BorderLayout.CENTER);
        p.add(UiTheme.row(save, UiTheme.button("Hủy", this::cancelForm)), BorderLayout.SOUTH);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(p, BorderLayout.NORTH);
        return top;
    }

    // ------------------------------------------------------------------ danh sách

    private void showList(String which) {
        boolean people = LIST_PASSENGERS.equals(which);
        (people ? showPassengers : showCards).setSelected(true);
        issued.setVisible(people);
        status.setVisible(!people);
        lists.show(listView, which);
    }

    private boolean showingPassengers() {
        return showPassengers.isSelected();
    }

    private void reloadList() {
        if (showingPassengers()) {
            passengers.firstPage();
        } else {
            cards.firstPage();
        }
    }

    public void load() {
        loadPassengers();
        loadCards();
    }

    /** Tìm {@code q}: chuỗi giống mã thẻ thì mở danh sách thẻ, còn lại tìm hành khách. */
    void search(String q) {
        query.setText(q);
        showList(CARD_LIKE.matcher(q.trim()).matches() ? LIST_CARDS : LIST_PASSENGERS);
        passengers.firstPage();
        cards.firstPage();
    }

    /** Cột "Thẻ": mã và trạng thái thẻ đang cấp, hoặc "Chưa cấp". */
    static String cardColumn(Passenger p) {
        return p.cardIssued() ? p.cardId() + " (" + Labels.code(p.cardStatus()) + ")" : "Chưa cấp";
    }

    private static String statusColumn(Card c) {
        return Labels.code(c.status()) + (c.blacklisted() ? " · DS đen" : "");
    }

    private void loadPassengers() {
        String q = query.getText().trim();
        Boolean filter = switch (issued.getSelectedIndex()) {
            case 1 -> Boolean.TRUE;
            case 2 -> Boolean.FALSE;
            default -> null;
        };
        int page = passengers.page();
        Async.net(this, () -> app.backend.passengers(q, filter, page, DataTable.PAGE_SIZE),
                (Page<Passenger> p) -> passengers.show(p.items(), p.total()));
    }

    private void loadCards() {
        String q = query.getText().trim();
        String s = (String) status.getSelectedItem();
        int page = cards.page();
        Async.net(this, () -> app.backend.cards(q, s, page, DataTable.PAGE_SIZE),
                (Page<Card> p) -> cards.show(p.items(), p.total()));
    }

    // ------------------------------------------------------------------ chi tiết hành khách

    private void showPassenger(Passenger p) {
        shownPassenger = p;
        pName.setText(p.fullName());
        UiTheme.paintChip(pCategory, p.category().label, UiTheme.Tone.NEUTRAL);
        pId.setText("#" + p.id());
        pDob.setText(String.valueOf(p.dateOfBirth()));
        pPhone.setText(p.phone() == null || p.phone().isBlank() ? "-" : p.phone());
        pIssue.setVisible(!p.cardIssued());
        pPhoto.show(null);
        if (p.hasPhoto()) {
            Async.net(this, () -> app.backend.photo(p.id()), bytes -> {
                if (shownPassenger == p) {
                    pPhoto.show(bytes);
                }
            });
        }
        pCards.removeAll();
        pCards.add(UiTheme.muted("Đang tải..."));
        // Tìm thẻ theo tên chủ thẻ rồi lọc đúng mã hành khách.
        Async.net(this, () -> app.backend.cards(p.fullName(), null, 0, DataTable.PAGE_SIZE).items().stream()
                .filter(c -> p.id().equals(c.passengerId())).toList(), owned -> {
                    if (shownPassenger == p) {
                        showOwnedCards(owned);
                    }
                });
        details.show(detail, D_PASSENGER);
    }

    private void showOwnedCards(List<Card> owned) {
        pCards.removeAll();
        if (owned.isEmpty()) {
            pCards.add(UiTheme.muted("Chưa có thẻ nào. Bấm 'Phát hành thẻ...' rồi cắm thẻ trắng."));
        }
        for (Card c : owned) {
            JButton b = UiTheme.button("<html><b>" + c.cardId() + "</b> &nbsp;·&nbsp; " + Labels.code(c.status())
                    + " &nbsp;·&nbsp; " + Money.format(c.balance()) + "</html>", () -> showCard(c));
            b.setHorizontalAlignment(JButton.LEFT);
            pCards.add(b);
        }
        pCards.revalidate();
        pCards.repaint();
    }

    private void onIssue() {
        if (shownPassenger != null) {
            nav.issueFor(shownPassenger);
        }
    }

    // ------------------------------------------------------------------ chi tiết thẻ

    private void showCard(Card c) {
        shownCard = c;
        cId.setText(c.cardId());
        UiTheme.paintChip(cStatus, Labels.code(c.status()), UiTheme.toneOf(c.status()));
        cOwner.setText(c.passengerName() == null ? "Chưa gắn hành khách" : c.passengerName());
        cOwner.setEnabled(c.passengerId() != null);
        cCategory.setText(c.category() == null ? "-" : c.category().label);
        cBalance.setText(Money.format(c.balance()));
        String pass = Labels.pass(c.passType(), c.passRoute(), c.passExpiry());
        cPass.setText(pass.isBlank() ? "-" : pass);
        cExpiry.setText(String.valueOf(c.cardExpiry()));
        cBlacklist.setText(c.blacklisted() ? "Có" : "Không");
        cBlacklist.setForeground(c.blacklisted() ? UiTheme.DANGER : UiTheme.TEXT_PRIMARY);
        String note = c.pendingTransfer() > 0 ? "Chờ chuyển " + Money.format(c.pendingTransfer())
                : c.replacedBy() != null ? "Đã thay bằng " + c.replacedBy() : c.statusReason();
        cNote.setText(note == null || note.isBlank() ? "-" : note);

        Set<Action> allowed = CardActions.available(c);
        actions.forEach((a, b) -> b.setVisible(allowed.contains(a)));
        dangerZone.setVisible(allowed.contains(Action.REVOKE));
        cNoActions.setText(allowed.isEmpty() ? "Thẻ đã " + Labels.code(c.status()).toLowerCase()
                + ", không còn thao tác nào." : " ");
        details.show(detail, D_CARD);
    }

    private void onOpenOwner() {
        Card c = shownCard;
        if (c != null && c.passengerId() != null) {
            Async.net(this, () -> app.backend.passenger(c.passengerId()), this::showPassenger);
        }
    }

    private void onStatus(String what, StatusChange change) {
        Card c = shownCard;
        if (c == null) {
            return;
        }
        String reason = Dialogs.text(this, what + " " + c.cardId() + ". Nhập lý do", "");
        if (reason == null) {
            return;
        }
        // Luồng thẻ: nếu chính thẻ này đang ở trong khe thì chip của nó cũng được cập nhật.
        Async.card(this, () -> {
            Card updated = change.run(c.cardId(), reason);
            String note = "";
            if (app.slots.isCardInserted() && c.cardId().equals(app.slots.getClient().getInfo().cardId())) {
                try {
                    note = ". " + app.admin.applyStatusToChip(app.slots.getClient());
                } catch (RuntimeException e) {
                    note = ". Chưa cập nhật được chip: " + Errors.describe(e);
                }
                app.slots.refreshCardInfo();
            }
            return new Object[] {updated, "Thẻ " + updated.cardId() + ": " + Labels.code(updated.status()) + note};
        }, result -> {
            if (shownCard == c) {
                showCard((Card) result[0]);
            }
            loadCards();
            loadPassengers();
            Toast.show(this, (String) result[1]);
        });
    }

    private void onReissue() {
        if (shownCard != null) {
            nav.reissue(shownCard.cardId());
        }
    }

    private void onLink() {
        Card c = shownCard;
        if (c == null) {
            return;
        }
        String q = Dialogs.text(this, "Gắn hành khách cho thẻ " + c.cardId() + ". Nhập tên hoặc số điện thoại", "");
        if (q != null) {
            Async.net(this, () -> app.backend.passengers(q.trim(), 0, DataTable.PAGE_SIZE).items().stream()
                    .filter(p -> p.category() == c.category()).toList(), found -> chooseAndLink(c, found));
        }
    }

    private void chooseAndLink(Card c, List<Passenger> found) {
        if (found.isEmpty()) {
            Dialogs.error(this, "Không có hành khách phù hợp với đối tượng của thẻ (" + c.category().label + ")");
            return;
        }
        JComboBox<Passenger> box = new JComboBox<>(found.toArray(Passenger[]::new));
        Object[] options = {"Gắn", "Hủy"};
        if (JOptionPane.showOptionDialog(this, box, "Hành khách của thẻ " + c.cardId(), JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, options, options[0]) == 0) {
            Passenger p = (Passenger) box.getSelectedItem();
            Async.net(this, () -> app.admin.linkPassenger(c.cardId(), p.id()), card -> {
                showCard(card);
                loadCards();
                Toast.show(this, "Đã gắn thẻ " + card.cardId() + " với " + p.fullName()
                        + ". Khi có thẻ, dùng 'Ghi lại hồ sơ từ Backend' ở màn hình Thẻ đang cắm.");
            });
        }
    }

    // ------------------------------------------------------------------ form hồ sơ

    /** Mở form đăng ký hành khách mới. */
    void startNew() {
        edit(null);
    }

    private void edit(Passenger p) {
        editing = p;
        newPhoto = null;
        formTitle.setText(p == null ? "Đăng ký hành khách" : "Sửa hồ sơ");
        fullName.setText(p == null ? "" : p.fullName());
        dob.setText(p == null ? "" : String.valueOf(p.dateOfBirth()));
        phone.setText(p == null ? "" : p.phone());
        category.setSelectedItem(p == null ? Category.NORMAL : p.category());
        photo.show(null);
        if (p != null && p.hasPhoto()) {
            Async.net(this, () -> app.backend.photo(p.id()), bytes -> {
                if (editing == p && newPhoto == null) {
                    photo.show(bytes);
                }
            });
        }
        details.show(detail, D_FORM);
        fullName.requestFocusInWindow();
    }

    private void cancelForm() {
        if (editing != null) {
            showPassenger(editing);
        } else {
            details.show(detail, D_EMPTY);
        }
    }

    private void onPhoto() {
        Passenger target = editing;
        File file = photo.chooseFile();
        if (file != null) {
            Async.net(this, () -> PhotoUtils.preparePhotoForCard(file), bytes -> {
                if (Objects.equals(editing, target)) {
                    newPhoto = bytes;
                    photo.show(bytes);
                }
            });
        }
    }

    private void onSave() {
        try {
            PassengerProfile data = Inputs.profile(fullName.getText(), dob.getText(), phone.getText(),
                    (Category) category.getSelectedItem());
            if (editing != null && editing.category() != data.category() && !Dialogs.confirm(this,
                    "Đổi đối tượng ở hồ sơ chưa đổi trên chip. Dùng 'Đổi đối tượng ưu tiên' ở màn hình Thẻ đang cắm "
                            + "khi có thẻ để chip tính giá đúng. Vẫn lưu hồ sơ?")) {
                return;
            }
            Long id = editing == null ? null : editing.id();
            boolean samePhone = editing != null && data.phone().equals(editing.phone());
            byte[] picture = newPhoto;
            Async.net(this, () -> samePhone ? List.<Passenger>of() : app.admin.othersWithPhone(data.phone(), id),
                    others -> {
                        if (others.isEmpty() || Dialogs.confirm(this, "Số điện thoại " + data.phone()
                                + " đã đăng ký cho " + others.get(0).fullName() + " (#" + others.get(0).id() + ")"
                                + (others.size() > 1 ? " và " + (others.size() - 1) + " người khác" : "")
                                + ".\nCó thể đang đăng ký trùng người. Vẫn lưu?")) {
                            save(id, data, picture);
                        }
                    });
        } catch (RuntimeException e) {
            Dialogs.error(this, Errors.describe(e));
        }
    }

    private void save(Long id, PassengerProfile data, byte[] picture) {
        boolean isNew = id == null;
        Async.net(this, () -> app.admin.savePassenger(id, data, picture), saved -> {
            editing = null;
            showPassenger(saved);
            loadPassengers();
            Toast.show(this, (isNew ? "Đã đăng ký " : "Đã lưu hồ sơ ") + saved.fullName() + " (#" + saved.id()
                    + ")" + (isNew ? ". Bấm 'Phát hành thẻ...' để cấp thẻ." : ""));
        });
    }
}
