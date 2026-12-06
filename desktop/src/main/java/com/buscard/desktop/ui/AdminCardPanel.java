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
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

/** Phát hành, cấp lại và bảo trì thẻ trong khe. */
public final class AdminCardPanel extends CardPanel {

    private static final String AUTO_ID = "Tự sinh khi phát hành";

    private final SmartCardVisualPanel visual = new SmartCardVisualPanel();

    private final JTextField passengerQuery = new JTextField(12);
    private final JComboBox<Passenger> passenger = new JComboBox<>();
    private final JTextField cardId = autoId();
    private final JTextField years = new JTextField("5", 4);
    private final JPasswordField pin = new JPasswordField(10);
    private final JButton issue = UiTheme.primary("Phát hành và kích hoạt", this::onIssue);

    private final JTextField oldCardId = new JTextField(14);
    private final JTextField newCardId = autoId();
    private final JTextField newYears = new JTextField("5", 4);
    private final JTextField reason = new JTextField(18);
    private final JPasswordField newPin = new JPasswordField(10);
    private final JButton reissue = UiTheme.primary("Cấp lại, chuyển số dư và vé tháng", this::onReissue);

    private final JLabel draft = UiTheme.muted(" ");
    private final JLabel idMeaning = UiTheme.muted(" ");
    private final JLabel pinTries = UiTheme.muted(" ");
    private final JButton resume = UiTheme.button("Tiếp tục phát hành dở dang", this::onResume);
    private final JButton applyStatus = UiTheme.button("Áp trạng thái Backend lên chip", () -> act(
            c -> app.admin.applyStatusToChip(c)));
    private final JButton renew = UiTheme.button("Gia hạn thẻ", this::onRenew);
    private final JButton changeCategory = UiTheme.button("Đổi đối tượng ưu tiên", this::onCategory);
    private final JButton resetTries = UiTheme.button("Mở khóa PIN (đặt lại số lần nhập sai)", this::onResetTries);
    private final JButton resetPin = UiTheme.button("Đặt lại PIN, ghi lại hồ sơ", this::onResetPin);
    private final JButton restore = UiTheme.button("Ghi lại hồ sơ từ Backend", this::onRestore);
    private final JButton revoke = UiTheme.danger("Thu hồi thẻ vĩnh viễn", this::onRevoke);

    public AdminCardPanel(AppContext app) {
        super(app);
        UiTheme.screen(this);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
                JPanel preview = new JPanel(new BorderLayout(0, 4));
        preview.add(visual, BorderLayout.NORTH);
        JPanel facts = new JPanel(new GridLayout(0, 1, 0, 2));
        facts.setOpaque(false);
        facts.add(idMeaning);
        facts.add(pinTries);
        preview.add(facts, BorderLayout.CENTER);
        left.add(UiTheme.createSectionCard("Thẻ đang cắm", preview));
        left.add(Box.createVerticalStrut(12));
        JPanel tools = new JPanel(new GridLayout(0, 1, 0, 6));
        for (Component c : new Component[] {draft, resume, applyStatus, renew, changeCategory, resetTries, resetPin,
                restore, revoke}) {
            tools.add(c);
        }
        left.add(UiTheme.createSectionCard("Thao tác trên thẻ", tools));
        add(UiTheme.side(left, 350), BorderLayout.WEST);

        JPanel issueBody = new JPanel(new BorderLayout(0, 8));
        JPanel search = UiTheme.row(passengerQuery, UiTheme.button("Tìm", this::loadPassengers));
        issueBody.add(UiTheme.form("Tìm hành khách:", search, "Hành khách:", passenger, "Mã thẻ:", cardId,
                "Thời hạn (năm):", years, "Mã PIN ban đầu:", pin), BorderLayout.CENTER);
        issueBody.add(issue, BorderLayout.SOUTH);

        JPanel reissueBody = new JPanel(new BorderLayout(0, 8));
        reissueBody.add(UiTheme.form("Mã thẻ cũ:", oldCardId, "Lý do:", reason, "Mã thẻ mới:", newCardId,
                "Thời hạn (năm):", newYears, "Mã PIN thẻ mới:", newPin), BorderLayout.CENTER);
        reissueBody.add(reissue, BorderLayout.SOUTH);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(UiTheme.createSectionCard("Phát hành thẻ mới (cần cắm thẻ trắng)", issueBody));
        right.add(Box.createVerticalStrut(12));
        right.add(UiTheme.createSectionCard("Cấp lại thẻ mất / hỏng (cần cắm thẻ trắng)", reissueBody));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(right, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.BG_CANVAS);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        passengerQuery.addActionListener(e -> loadPassengers());
        cardChanged(true);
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


    public void loadPassengers() {
        String q = passengerQuery.getText().trim();
        Async.net(this, () -> app.backend.passengers(q, 0, 50).items(), (List<Passenger> items) -> {
            Passenger selected = (Passenger) passenger.getSelectedItem();
            passenger.removeAllItems();
            items.forEach(passenger::addItem);
            if (selected != null) {
                items.stream().filter(p -> p.id().equals(selected.id())).findFirst()
                        .ifPresent(passenger::setSelectedItem);
            }
        });
    }

    /** Điền sẵn form cấp lại (từ danh sách thẻ). */
    void prepareReissue(String cardToReplace) {
        oldCardId.setText(cardToReplace);
        reason.requestFocusInWindow();
    }

    @Override
    protected void cardChanged(boolean newCard) {
        boolean blank = card != null && card.state() == CardState.INSTALLED;
        boolean usable = card != null && !blank && card.state() != CardState.REVOKED;
        issue.setEnabled(blank);
        reissue.setEnabled(blank);
        boolean resumable = usable && (card.state() == CardState.PERSONALIZED || hasDraft());
        resume.setEnabled(usable);
        draft.setText(resumable ? "Thẻ này phát hành chưa xong" : " ");
        draft.setForeground(UiTheme.WARNING);
        for (JButton b : new JButton[] {applyStatus, renew, changeCategory, resetPin, restore, revoke}) {
            b.setEnabled(usable);
        }
        boolean wrongPins = usable && card.pinTriesRemaining() < CardConstants.PIN_TRY_LIMIT;
        resetTries.setEnabled(wrongPins);
        idMeaning.setText(card == null || blank ? " "
                : CardIds.describe(card.cardId()).orElse("Mã thẻ theo định dạng cũ (trước khi tự sinh)"));
        pinTries.setText(!usable ? " " : card.pinTriesRemaining() == 0
                ? "PIN bị khóa: đã nhập sai " + CardConstants.PIN_TRY_LIMIT + " lần"
                : "PIN: còn " + card.pinTriesRemaining() + "/" + CardConstants.PIN_TRY_LIMIT + " lần thử");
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
        withCard(work, message -> Dialogs.info(this, message));
    }

    private void showIssued(IssueResult r) {
        pin.setText("");
        newPin.setText("");
        loadPassengers();
        Dialogs.info(this, "Thẻ " + r.card().cardId() + " đã sẵn sàng.\n"
                + CardIds.describe(r.card().cardId()).map(d -> d + "\n").orElse("")
                + String.join("\n", r.steps()));
    }

    /** Lỗi để thẻ ở trạng thái có thể tiếp tục; hãy nói rõ điều đó. */
    private void runIssue(Function<BusCardClient, IssueResult> work) {
        Async.card(this, () -> callCard(work), this::showIssued, t -> Dialogs.error(this, Errors.describe(t)
                + (card != null && card.state() != CardState.INSTALLED
                        ? "\nThẻ giữ nguyên các bước đã làm. Bấm 'Tiếp tục phát hành dở dang' để làm tiếp." : "")));
    }

    private void onIssue() {
        try {
            Passenger p = (Passenger) passenger.getSelectedItem();
            if (p == null) {
                Dialogs.error(this, "Hãy tìm và chọn hành khách");
                return;
            }
            LocalDate expiry = LocalDate.now().plusYears(Inputs.years(years.getText()));
            String code = Inputs.pin(new String(pin.getPassword()));
            if (p.cardIssued() && !Dialogs.confirm(this, p.fullName() + " đã được cấp thẻ " + p.cardId() + " ("
                    + Labels.code(p.cardStatus()) + ").\nThẻ mất hoặc hỏng thì nên dùng 'Cấp lại' để chuyển số dư."
                    + "\nVẫn phát hành thêm một thẻ mới?")) {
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
            String code = Inputs.pin(new String(newPin.getPassword()));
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
                return "Đã đặt lại PIN và ghi lại hồ sơ";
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
