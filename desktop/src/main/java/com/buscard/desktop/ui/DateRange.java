package com.buscard.desktop.ui;

import com.buscard.desktop.service.Errors;
import com.buscard.desktop.service.Inputs;
import com.buscard.desktop.service.ServiceException;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Ô ngày từ/đến kèm ô chọn nhanh khoảng thời gian; ô trống nghĩa là không giới hạn. Ngày gõ được theo dd/MM/yyyy
 * hoặc yyyy-MM-dd.
 */
final class DateRange extends JPanel {

    record Value(LocalDate from, LocalDate to) {
    }

    private static final String CUSTOM = "Tùy chọn";
    private static final String[] PRESETS = {"Hôm nay", "7 ngày qua", "30 ngày qua", "Tháng này", "Tháng trước",
        CUSTOM};

    private final JComboBox<String> preset = new JComboBox<>(PRESETS);
    private final JTextField from = new JTextField(9);
    private final JTextField to = new JTextField(9);
    private Runnable onPicked = () -> { };
    private boolean filling;

    DateRange(int days) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 0));
        setOpaque(false);
        fill(LocalDate.now().minusDays(days - 1L), LocalDate.now());
        preset.setSelectedItem(days == 7 ? "7 ngày qua" : days == 30 ? "30 ngày qua" : CUSTOM);
        preset.addActionListener(e -> pick());
        javax.swing.event.DocumentListener typed = new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                edited();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                edited();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                edited();
            }
        };
        from.getDocument().addDocumentListener(typed);
        to.getDocument().addDocumentListener(typed);
        from.setToolTipText("dd/MM/yyyy, để trống là không giới hạn");
        to.setToolTipText("dd/MM/yyyy, để trống là không giới hạn");
        add(preset);
        add(new JLabel("Từ:"));
        add(from);
        add(new JLabel("Đến:"));
        add(to);
    }

    /** Chạy {@code action} (thường là tải lại) khi người dùng chọn một khoảng có sẵn. */
    DateRange whenPicked(Runnable action) {
        onPicked = action;
        return this;
    }

    private void pick() {
        LocalDate today = LocalDate.now();
        String p = (String) preset.getSelectedItem();
        switch (p == null ? CUSTOM : p) {
            case "Hôm nay" -> fill(today, today);
            case "7 ngày qua" -> fill(today.minusDays(6), today);
            case "30 ngày qua" -> fill(today.minusDays(29), today);
            case "Tháng này" -> fill(today.withDayOfMonth(1), today);
            case "Tháng trước" -> fill(today.minusMonths(1).withDayOfMonth(1), today.withDayOfMonth(1).minusDays(1));
            default -> {
                from.requestFocusInWindow();
                return;
            }
        }
        onPicked.run();
    }

    private void fill(LocalDate a, LocalDate b) {
        filling = true;
        from.setText(Inputs.formatDate(a));
        to.setText(Inputs.formatDate(b));
        filling = false;
    }

    /** Gõ tay vào ô ngày thì ô chọn nhanh chuyển về "Tùy chọn". */
    private void edited() {
        if (!filling && !CUSTOM.equals(preset.getSelectedItem())) {
            javax.swing.SwingUtilities.invokeLater(() -> {
                ActionListener[] ls = preset.getActionListeners();
                for (ActionListener l : ls) {
                    preset.removeActionListener(l);
                }
                preset.setSelectedItem(CUSTOM);
                for (ActionListener l : ls) {
                    preset.addActionListener(l);
                }
            });
        }
    }

    /** Null (sau khi đã báo người vận hành) khi ngày không hợp lệ. */
    Value valueOrWarn(Component owner) {
        try {
            LocalDate a = Inputs.optionalDate("Ngày bắt đầu", from.getText());
            LocalDate b = Inputs.optionalDate("Ngày kết thúc", to.getText());
            if (a != null && b != null && a.isAfter(b)) {
                throw new ServiceException("Ngày bắt đầu phải trước ngày kết thúc");
            }
            return new Value(a, b);
        } catch (ServiceException e) {
            Dialogs.error(owner, Errors.describe(e));
            return null;
        }
    }
}
