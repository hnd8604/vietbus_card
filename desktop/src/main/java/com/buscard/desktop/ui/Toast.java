package com.buscard.desktop.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Thông báo thành công nhỏ ở góc dưới bên phải, tự tắt sau vài giây và không chặn thao tác như hộp thoại.
 * Lỗi và xác nhận vẫn dùng {@link Dialogs}.
 */
final class Toast extends JPanel {

    private static final String CURRENT = "vietbus.toast";
    private static final Color BG = new Color(0x0F172A);
    private static final int MARGIN = 20;

    private final Timer timer;

    private Toast(String message, Runnable close) {
        super(new BorderLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        String safe = message.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>");
        // Thông báo dài thì xuống dòng trong khung rộng cố định.
        String body = message.length() > 60 ? "<body style='width:320px'>" : "";
        JLabel text = new JLabel("<html>" + body + "✓&nbsp; " + safe + "</html>");
        text.setForeground(Color.WHITE);
        text.setFont(UiTheme.font(Font.PLAIN, 13));
        add(text, BorderLayout.CENTER);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Bấm để đóng");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                close.run();
            }
        });
        // Đủ thời gian đọc: 3 giây cộng thêm theo độ dài, tối đa 9 giây.
        timer = new Timer(Math.min(9_000, 3_000 + message.length() * 40), e -> close.run());
        timer.setRepeats(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(BG);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
        g2.dispose();
    }

    /** Hiện {@code message} trong cửa sổ chứa {@code owner}; thay thông báo đang hiện nếu có. */
    static void show(Component owner, String message) {
        JRootPane root = owner == null ? null : SwingUtilities.getRootPane(owner);
        if (root == null || message == null || message.isBlank()) {
            return;
        }
        JLayeredPane layers = root.getLayeredPane();
        if (layers.getClientProperty(CURRENT) instanceof Toast old) {
            old.dismiss(layers);
        }
        Toast[] holder = new Toast[1];
        holder[0] = new Toast(message.strip(), () -> holder[0].dismiss(layers));
        Toast toast = holder[0];
        Dimension d = toast.getPreferredSize();
        toast.setBounds(layers.getWidth() - d.width - MARGIN, layers.getHeight() - d.height - MARGIN, d.width,
                d.height);
        layers.add(toast, JLayeredPane.POPUP_LAYER);
        layers.putClientProperty(CURRENT, toast);
        layers.revalidate();
        layers.repaint();
        toast.timer.start();
    }

    private void dismiss(JLayeredPane layers) {
        timer.stop();
        if (getParent() == layers) {
            layers.remove(this);
            layers.repaint(getBounds());
        }
        if (layers.getClientProperty(CURRENT) == this) {
            layers.putClientProperty(CURRENT, null);
        }
    }
}
