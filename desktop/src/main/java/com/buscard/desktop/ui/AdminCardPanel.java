package com.buscard.desktop.ui;

import com.buscard.common.BusCardClient;
import com.buscard.common.CardConstants;
import com.buscard.common.CardConstants.CardState;
import com.buscard.common.CardConstants.Category;
import com.buscard.common.CardIds;
import com.buscard.desktop.AppContext;
import com.buscard.desktop.net.Api.Passenger;
import com.buscard.desktop.net.LocalStorageException;
import com.buscard.desktop.service.AdminService.IssueResult;
import com.buscard.desktop.service.Errors;
import com.buscard.desktop.service.Inputs;
import com.buscard.desktop.service.Labels;
import com.buscard.desktop.service.ServiceException;
import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Font;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;

/**
 * "Thẻ đang cắm": nội dung đổi theo thẻ trong khe. Không có thẻ thì hướng dẫn cắm thẻ; thẻ trắng thì phát hành hoặc
 * cấp lại; thẻ đã phát hành thì các thao tác bảo trì chia nhóm; thẻ đã thu hồi thì không còn thao tác.
 */
public final class AdminCardPanel extends CardPanel {

    private static final String AUTO_ID = "Tự sinh khi phát hành";
    private static final String NONE = "none";
    private static final String BLANK = "blank";
    private static final String ISSUED = "issued";
    private static final String REVOKED = "revoked";
    private static final String MODE_NEW = "new";
    private static final String MODE_REPLACE = "replace";

    private final Navigator nav;
    private final SmartCardVisualPanel visual = new SmartCardVisualPanel();
    private final JLabel idMeaning = UiTheme.muted(" ");
    private final CardLayout views = new CardLayout();
    private final JPanel view = new JPanel(views);
    private final JLabel waiting = new JLabel(" ");

    // Thẻ trắng: phát hành mới hoặc thay thẻ
    private final JToggleButton modeNew = modeButton("Thẻ mới cho hành khách");
    private final JToggleButton modeReplace = modeButton("Thay thẻ mất hoặc hỏng");
    private final CardLayout modes = new CardLayout();
    private final JPanel modeView = new JPanel(modes);

    private final JTextField passengerQuery = new JTextField(14);
    private final JComboBox<Passenger> passenger = new JComboBox<>();
    private final JTextField years = new JTextField("5", 4);
    private final JPasswordField pin = new JPasswordField(10);
    private final JPasswordField pinAgain = new JPasswordField(10);
    private final JButton issue = UiTheme.primary("Phát hành và kích hoạt", this::onIssue);

    private final JTextField oldCardId = new JTextField(14);
    private final JTextField reason = new JTextField(18);
    private final JTextField newYears = new JTextField("5", 4);
    private final JPasswordField newPin = new JPasswordField(10);
    private final JPasswordField newPinAgain = new JPasswordField(10);
    private final JButton reissue = UiTheme.primary("Cấp lại thẻ", this::onReissue);

    // Thẻ đã phát hành
    private final JPanel draftBanner;
    private final JButton resume = UiTheme.primary("Tiếp tục phát hành", this::onResume);
    private final JLabel pinTries = UiTheme.muted(" ");
    private final JButton renew = UiTheme.button("Gia hạn thẻ", this::onRenew);
    private final JButton changeCategory = UiTheme.button("Đổi đối tượng ưu tiên", this::onCategory);
    private final JButton resetTries = UiTheme.button("Mở khóa PIN", this::onResetTries);
    private final JButton resetPin = UiTheme.button("Đặt lại PIN", this::onResetPin);
    private final JButton applyStatus = UiTheme.button("Áp trạng thái Backend lên chip", () -> act(
            c -> app.admin.applyStatusToChip(c)));
    private final JButton restore = UiTheme.button("Ghi lại hồ sơ từ Backend", this::onRestore);
    private final JButton revoke = UiTheme.danger("Thu hồi thẻ vĩnh viễn", this::onRevoke);

    public AdminCardPanel(AppContext app, Navigator nav) {
        super(app);
        this.nav = nav;
        UiTheme.screen(this);
        draftBanner = UiTheme.banner(new JLabel("Thẻ này phát hành chưa xong. Nhập lại PIN đã đặt để làm tiếp."),
                UiTheme.Tone.WARN, resume);

        JPanel preview = new JPanel(new BorderLayout(0, 8));
        preview.add(visual, BorderLayout.NORTH);
        preview.add(idMeaning, BorderLayout.CENTER);
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(UiTheme.createSectionCard("Thẻ trong khe", preview));
        add(UiTheme.side(left, 350), BorderLayout.WEST);

        JLabel hint = new JLabel("<html><div style='text-align:center;width:360px'>Chọn khe ở thanh phía trên rồi "
                + "bấm <b>Cắm thẻ</b>.<br>Thẻ trắng sẽ hiện form phát hành; thẻ đã phát hành hiện các thao tác bảo "
                + "trì.</div></html>");
        JPanel none = UiTheme.emptyState("Chưa có thẻ trong khe", hint);
        waiting.setFont(UiTheme.font(Font.BOLD, 13));
        waiting.setForeground(UiTheme.PRIMARY_DARK);
        waiting.setHorizontalAlignment(JLabel.CENTER);
        JPanel noneBox = new JPanel(new BorderLayout());
        noneBox.setOpaque(false);
        noneBox.add(none, BorderLayout.CENTER);
        noneBox.add(waiting, BorderLayout.SOUTH);
        view.add(noneBox, NONE);
        view.add(scroll(blankView()), BLANK);
        view.add(scroll(issuedView()), ISSUED);
        view.add(UiTheme.emptyState("Thẻ đã bị thu hồi", new JLabel("<html><div style='text-align:center;"
                + "width:360px'>Thẻ này không dùng lại được. Nếu là thẻ ảo, có thể rút thẻ rồi bấm <b>Làm trắng</b> "
                + "để làm trắng khe.</div></html>")), REVOKED);
        view.setOpaque(false);
        add(view, BorderLayout.CENTER);

        passengerQuery.addActionListener(e -> loadPassengers());
        passengerQuery.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tên hoặc số điện thoại");
        passenger.setRenderer(passengerRenderer());
        cardChanged(true);
    }

    private static JToggleButton modeButton(String text) {
        JToggleButton b = new JToggleButton(text);
        b.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TAB);
        b.setFont(UiTheme.font(Font.BOLD, 13));
        return b;
    }

    private static JScrollPane scroll(JPanel content) {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(content, BorderLayout.NORTH);
        JScrollPane s = new JScrollPane(top);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.setOpaque(false);
        s.getViewport().setOpaque(false);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    private static JPanel stack(Component... parts) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                p.add(Box.createVerticalStrut(12));
            }
            ((JComponent) parts[i]).setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(parts[i]);
        }
        return p;
    }

    // ------------------------------------------------------------------ thẻ trắng

    private JPanel blankView() {
        ButtonGroup g = new ButtonGroup();
        g.add(modeNew);
        g.add(modeReplace);
        modeNew.addActionListener(e -> modes.show(modeView, MODE_NEW));
        modeReplace.addActionListener(e -> modes.show(modeView, MODE_REPLACE));
        modeNew.setSelected(true);
        JPanel tabs = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        tabs.setOpaque(false);
        tabs.add(modeNew);
        tabs.add(modeReplace);

        JPanel search = new JPanel(new BorderLayout(6, 0));
        search.setOpaque(false);
        search.add(passengerQuery, BorderLayout.CENTER);
        search.add(UiTheme.button("Tìm", this::loadPassengers), BorderLayout.EAST);
        JButton register = UiTheme.button("Đăng ký hành khách mới...", nav::registerPassenger);
        JPanel who = new JPanel(new BorderLayout(0, 6));
        who.add(UiTheme.form("Tìm:", search, "Hành khách:", passenger), BorderLayout.CENTER);
        who.add(UiTheme.row(UiTheme.muted("Chưa có hồ sơ?"), register), BorderLayout.SOUTH);

        JPanel newCard = new JPanel(new BorderLayout(0, 10));
        newCard.add(UiTheme.form("Mã thẻ:", autoId(), "Thời hạn (năm):", years, "Mã PIN ban đầu:", pin,
                "Nhập lại PIN:", pinAgain), BorderLayout.CENTER);
        newCard.add(UiTheme.row(issue, UiTheme.muted("Hành khách tự đổi PIN tại máy bán vé")), BorderLayout.SOUTH);
        modeView.add(stack(UiTheme.createSectionCard("1. Chọn hành khách", who),
                UiTheme.createSectionCard("2. Thông tin thẻ", newCard)), MODE_NEW);

        JPanel replace = new JPanel(new BorderLayout(0, 10));
        replace.add(UiTheme.form("Mã thẻ cũ:", oldCardId, "Lý do:", reason, "Mã thẻ mới:", autoId(),
                "Thời hạn (năm):", newYears, "Mã PIN thẻ mới:", newPin, "Nhập lại PIN:", newPinAgain),
                BorderLayout.CENTER);
        replace.add(UiTheme.row(reissue, UiTheme.muted("Thẻ cũ bị vô hiệu; số dư và vé tháng còn hạn chuyển sang "
                + "thẻ mới")), BorderLayout.SOUTH);
        modeView.add(stack(UiTheme.createSectionCard("Thay thẻ", replace)), MODE_REPLACE);
        modeView.setOpaque(false);

        return stack(tabs, modeView);
    }

    /**
     * Ô mã thẻ chỉ để xem: Backend cấp mã theo thứ tự lúc phát hành (VB + năm + chữ cái đối tượng + số thứ tự,
     * ví dụ VB26H00042), nên người vận hành không tự đặt mã.
     */
    private static JTextField autoId() {
        JTextField f = new JTextField(AUTO_ID, 18);
        f.setEditable(false);
        f.setToolTipText("<html>Mã tự sinh theo thứ tự: VB + năm phát hành + đối tượng + số thứ tự trong năm.<br>"
                + "T thông thường, H học sinh - sinh viên, C người cao tuổi, K người khuyết tật.<br>"
                + "Ví dụ VB26H00042: phát hành 2026, HSSV, thẻ thứ 42 của năm.</html>");
        return f;
    }

    private static DefaultListCellRenderer passengerRenderer() {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focus) {
                String text = value instanceof Passenger p ? p.fullName() + " · " + p.category().label
                        + (p.phone() == null || p.phone().isBlank() ? "" : " · " + p.phone())
                        + (p.cardIssued() ? " · đã có thẻ " + p.cardId() : "")
                        : index < 0 ? "Chọn hành khách..." : "";
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        };
    }

    // ------------------------------------------------------------------ thẻ đã phát hành

    private JPanel issuedView() {
        JPanel info = new JPanel(new BorderLayout(0, 8));
        info.add(UiTheme.muted("Hạn thẻ và đối tượng ưu tiên được ghi lên chip để máy quẹt tính giá."),
                BorderLayout.NORTH);
        info.add(UiTheme.row(renew, changeCategory), BorderLayout.CENTER);

        JPanel pinBox = new JPanel(new BorderLayout(0, 8));
        pinBox.add(pinTries, BorderLayout.NORTH);
        pinBox.add(UiTheme.row(resetTries, resetPin), BorderLayout.CENTER);
        resetTries.setToolTipText("Đặt lại số lần nhập sai; hành khách tiếp tục dùng PIN cũ");
        resetPin.setToolTipText("Đặt PIN mới; hồ sơ và ảnh được ghi lại từ Backend vì chúng mã hóa bằng PIN");

        JPanel sync = new JPanel(new BorderLayout(0, 8));
        sync.add(UiTheme.muted("Dùng khi chip và Backend lệch nhau, ví dụ thẻ bị khóa ở Backend lúc không cắm."),
                BorderLayout.NORTH);
        sync.add(UiTheme.row(applyStatus, restore), BorderLayout.CENTER);

        JPanel danger = new JPanel(new BorderLayout(0, 8));
        danger.add(UiTheme.muted("Thẻ bị vô hiệu trên chip và Backend, không khôi phục được."), BorderLayout.NORTH);
        danger.add(UiTheme.row(revoke), BorderLayout.CENTER);

        return stack(draftBanner, UiTheme.createSectionCard("Thông tin thẻ", info),
                UiTheme.createSectionCard("Mã PIN", pinBox),
                UiTheme.createSectionCard("Đồng bộ với Backend", sync),
                UiTheme.createSectionCard("Thu hồi", danger));
    }

    // ------------------------------------------------------------------ dữ liệu

    public void loadPassengers() {
        String q = passengerQuery.getText().trim();
        Async.net(this, () -> app.backend.passengers(q, 0, 50).items(), (List<Passenger> items) -> {
            Passenger selected = (Passenger) passenger.getSelectedItem();
            passenger.removeAllItems();
            // người chưa có thẻ lên đầu; không chọn sẵn ai để tránh phát hành nhầm cho người đã có thẻ
            items.stream().sorted(java.util.Comparator.comparing(Passenger::cardIssued))
                    .forEach(passenger::addItem);
            passenger.setSelectedIndex(-1);
            if (selected != null) {
                items.stream().filter(p -> p.id().equals(selected.id())).findFirst()
                        .ifPresent(passenger::setSelectedItem);
            }
        });
    }

    /** Điền sẵn form phát hành cho {@code p} (từ "Hành khách và thẻ"). */
    void prepareIssue(Passenger p) {
        modeNew.setSelected(true);
        modes.show(modeView, MODE_NEW);
        passengerQuery.setText(p.fullName());
        passenger.removeAllItems();
        passenger.addItem(p);
        passenger.setSelectedItem(p);
        waiting.setText("Đang chuẩn bị phát hành cho " + p.fullName() + ": hãy cắm một thẻ trắng.");
        pin.requestFocusInWindow();
        remindBlank();
    }

    /** Điền sẵn form cấp lại (từ danh sách thẻ). */
    void prepareReissue(String cardToReplace) {
        modeReplace.setSelected(true);
        modes.show(modeView, MODE_REPLACE);
        oldCardId.setText(cardToReplace);
        waiting.setText("Đang chuẩn bị cấp lại thẻ " + cardToReplace + ": hãy cắm một thẻ trắng.");
        reason.requestFocusInWindow();
        remindBlank();
    }

    private void remindBlank() {
        if (card != null && card.state() != CardState.INSTALLED) {
            Toast.show(this, "Thẻ đang cắm đã phát hành. Hãy rút thẻ và cắm một thẻ trắng.");
        }
    }

    @Override
    protected void cardChanged(boolean newCard) {
        boolean blank = card != null && card.state() == CardState.INSTALLED;
        boolean usable = card != null && !blank && card.state() != CardState.REVOKED;
        views.show(view, card == null ? NONE : blank ? BLANK : usable ? ISSUED : REVOKED);
        issue.setEnabled(blank);
        reissue.setEnabled(blank);
        for (JButton b : new JButton[] {applyStatus, renew, changeCategory, resetPin, restore, revoke}) {
            b.setEnabled(usable);
        }
        boolean resumable = usable && (card.state() == CardState.PERSONALIZED || hasDraft());
        draftBanner.setVisible(resumable);
        resume.setEnabled(resumable);
        boolean wrongPins = usable && card.pinTriesRemaining() < CardConstants.PIN_TRY_LIMIT;
        resetTries.setVisible(wrongPins);
        resetTries.setEnabled(wrongPins);
        idMeaning.setText(card == null || blank ? (blank ? "Thẻ trắng, sẵn sàng phát hành" : " ")
                : CardIds.describe(card.cardId()).orElse(" "));
        pinTries.setText(!usable ? " " : card.pinTriesRemaining() == 0
                ? "PIN bị khóa: đã nhập sai " + CardConstants.PIN_TRY_LIMIT + " lần"
                : "Còn " + card.pinTriesRemaining() + "/" + CardConstants.PIN_TRY_LIMIT + " lần nhập PIN"
                        + (card.pinChangeRequired() ? " · hành khách chưa đổi PIN do quầy cấp" : ""));
        pinTries.setForeground(wrongPins ? UiTheme.WARNING : UiTheme.TEXT_MUTED);
        if (card == null) {
            visual.clearCard();
        } else {
            visual.setCardData(app.slots.getActiveCardName(), card, null);
        }
    }

    private boolean hasDraft() {
        try {
            return app.admin.draftFor(card) != null;
        } catch (LocalStorageException e) {
            return false;
        }
    }

    private void act(Function<BusCardClient, String> work) {
        withCard(work, message -> Toast.show(this, message));
    }

    private void showIssued(IssueResult r) {
        for (JPasswordField f : new JPasswordField[] {pin, pinAgain, newPin, newPinAgain}) {
            f.setText("");
        }
        reason.setText("");
        waiting.setText(" ");
        loadPassengers();
        Dialogs.info(this, "Thẻ " + r.card().cardId() + " đã sẵn sàng.\n"
                + CardIds.describe(r.card().cardId()).map(d -> d + "\n").orElse("")
                + String.join("\n", r.steps())
                + "\n\nLần đầu dùng thẻ, hành khách phải đổi mã PIN tại máy bán vé (PIN mới khác PIN quầy cấp).");
    }

    /** Lỗi để thẻ ở trạng thái có thể tiếp tục; hãy nói rõ điều đó. */
    private void runIssue(Function<BusCardClient, IssueResult> work) {
        Async.card(this, () -> callCard(work), this::showIssued, t -> Dialogs.error(this, Errors.describe(t)
                + (card != null && card.state() != CardState.INSTALLED
                        ? "\nThẻ giữ nguyên các bước đã làm. Bấm 'Tiếp tục phát hành' để làm tiếp." : "")));
    }

    /** PIN hợp lệ và hai lần nhập khớp nhau. */
    private static String confirmedPin(JPasswordField first, JPasswordField again) {
        String code = Inputs.pin(new String(first.getPassword()));
        if (!code.equals(new String(again.getPassword()))) {
            throw new ServiceException("Hai lần nhập PIN không khớp");
        }
        return code;
    }

    private void onIssue() {
        try {
            Passenger p = (Passenger) passenger.getSelectedItem();
            if (p == null) {
                Dialogs.error(this, "Hãy tìm và chọn hành khách");
                return;
            }
            LocalDate expiry = LocalDate.now().plusYears(Inputs.years(years.getText()));
            String code = confirmedPin(pin, pinAgain);
            if (p.cardIssued() && !Dialogs.confirm(this, p.fullName() + " đã được cấp thẻ " + p.cardId() + " ("
                    + Labels.code(p.cardStatus()) + ").\nThẻ mất hoặc hỏng thì nên dùng 'Thay thẻ mất hoặc hỏng' "
                    + "để chuyển số dư.\nVẫn phát hành thêm một thẻ mới?")) {
                return;
            }
            runIssue(c -> app.admin.issue(c, null, expiry, p.id(), code));
        } catch (RuntimeException e) {
            Dialogs.error(this, Errors.describe(e));
        }
    }

    private void onReissue() {
        try {
            String old = Inputs.cardId(oldCardId.getText());
            String why = Inputs.reason(reason.getText());
            LocalDate expiry = LocalDate.now().plusYears(Inputs.years(newYears.getText()));
            String code = confirmedPin(newPin, newPinAgain);
            if (Dialogs.confirm(this, "Thẻ cũ " + old + " sẽ bị vô hiệu vĩnh viễn. Cấp lại sang thẻ mới "
                    + "(mã tự sinh)?")) {
                runIssue(c -> app.admin.reissue(c, old, null, expiry, why, code, LocalDateTime.now()));
            }
        } catch (RuntimeException e) {
            Dialogs.error(this, Errors.describe(e));
        }
    }

    private void onResume() {
        String code = Dialogs.pin(this, "Nhập PIN đã đặt cho thẻ khi bắt đầu phát hành");
        if (code != null) {
            runIssue(c -> app.admin.resume(c, code, LocalDateTime.now()));
        }
    }

    private void onRenew() {
        String text = Dialogs.text(this, "Hạn hiện tại: " + card.cardExpiry() + "\nSố năm kể từ hôm nay (1-20)", "5");
        if (text != null) {
            act(c -> "Hạn thẻ mới: " + app.admin.renew(c, text));
        }
    }

    private void onCategory() {
        JComboBox<Category> box = new JComboBox<>(Category.values());
        box.setSelectedItem(card.category());
        box.setRenderer(categoryRenderer());
        Object[] options = {"Đổi", "Hủy"};
        if (JOptionPane.showOptionDialog(this, box, "Đối tượng ưu tiên", JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, options, options[0]) == 0) {
            Category target = (Category) box.getSelectedItem();
            act(c -> {
                app.admin.changeCategory(c, target);
                return "Đã đổi đối tượng: " + target.label + ". Hãy ghi lại hồ sơ khi hành khách có mặt (cần PIN).";
            });
        }
    }

    static DefaultListCellRenderer categoryRenderer() {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? "" : ((Category) value).label, index,
                        selected, focus);
            }
        };
    }

    private void onResetTries() {
        if (Dialogs.confirm(this, "Đặt lại số lần nhập sai PIN cho thẻ " + card.cardId() + "?\nHành khách tiếp tục "
                + "dùng PIN cũ; hồ sơ và ảnh trên thẻ giữ nguyên. Chỉ làm khi đã xác minh đúng chủ thẻ.")) {
            act(c -> app.admin.resetPinTries(c));
        }
    }

    private void onResetPin() {
        String code = Dialogs.confirm(this, "Đặt lại PIN cho thẻ " + card.cardId()
                + "? Hồ sơ và ảnh trên thẻ sẽ được ghi lại từ Backend.")
                ? Dialogs.pin(this, "Nhập PIN mới (4-8 chữ số)") : null;
        if (code != null) {
            act(c -> {
                app.admin.resetPin(c, code);
                return "Đã đặt lại PIN và ghi lại hồ sơ. Hành khách phải đổi PIN này ở lần dùng tới.";
            });
        }
    }

    private void onRestore() {
        String code = Dialogs.pin(this, "Nhập PIN của thẻ");
        if (code != null) {
            act(c -> {
                app.admin.restoreProfile(c, code);
                return "Đã ghi lại hồ sơ và ảnh từ Backend";
            });
        }
    }

    private void onRevoke() {
        String why = Dialogs.text(this, "Thu hồi vĩnh viễn thẻ " + card.cardId() + " (" + Labels.state(card,
                LocalDate.now()) + "). Nhập lý do", "");
        if (why != null) {
            String id = card.cardId();
            act(c -> {
                app.admin.revoke(id, why);
                return "Đã thu hồi. " + app.admin.applyStatusToChip(c);
            });
        }
    }
}
