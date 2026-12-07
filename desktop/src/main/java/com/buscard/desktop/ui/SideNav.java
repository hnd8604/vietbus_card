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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

/** Thanh điều hướng bên trái: tên ứng dụng, các mục chia theo nhóm, và vùng tài khoản ở đáy. */
final class SideNav extends JPanel {

    static final int WIDTH = 232;
    private static final Color SELECTED_BG = new Color(0xE0F2FE);   // Sky-100
    private static final Color HOVER_BG = new Color(0xF1F5F9);

    private final Consumer<String> onSelect;
    private final JPanel items = new JPanel();
    private final ButtonGroup group = new ButtonGroup();
    private final Map<String, Item> byTitle = new LinkedHashMap<>();

    SideNav(String brand, String subtitle, Consumer<String> onSelect) {
        super(new BorderLayout());
        this.onSelect = onSelect;
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UiTheme.BORDER_SUBTLE));
        setPreferredSize(new Dimension(WIDTH, 100));

        JPanel head = new JPanel(new BorderLayout(0, 2));
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(18, 18, 10, 18));
        JLabel name = new JLabel(brand);
        name.setFont(UiTheme.font(Font.BOLD, 17));
        name.setForeground(UiTheme.PRIMARY_DARK);
        head.add(name, BorderLayout.NORTH);
        JLabel sub = UiTheme.muted(subtitle);
        sub.setFont(UiTheme.font(Font.PLAIN, 12));
        head.add(sub, BorderLayout.SOUTH);
        add(head, BorderLayout.NORTH);

        items.setOpaque(false);
        items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
        items.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(items, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    /** Vùng cố định ở đáy thanh (tài khoản, kết nối). */
    void setFooter(JComponent footer) {
        add(footer, BorderLayout.SOUTH);
    }

    /** Tiêu đề nhóm cho các mục thêm sau đó. */
    void group(String title) {
        JLabel l = new JLabel(title.toUpperCase());
        l.setFont(UiTheme.font(Font.BOLD, 11));
        l.setForeground(new Color(0x94A3B8));
        l.setBorder(BorderFactory.createEmptyBorder(10, 10, 3, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        items.add(l);
    }

    void item(String title) {
        Item b = new Item(title);
        b.addActionListener(e -> onSelect.accept(title));
        group.add(b);
        byTitle.put(title, b);
        items.add(b);
        items.add(Box.createVerticalStrut(2));
    }

    void select(String title) {
        Item b = byTitle.get(title);
        if (b != null) {
            b.setSelected(true);
        }
    }

    /** Số cần chú ý cạnh tên mục; 0 thì ẩn. */
    void badge(String title, long count) {
        Item b = byTitle.get(title);
        if (b != null) {
            b.setText(count <= 0 ? title : "<html>" + title + "&nbsp;&nbsp;<b style='color:#DC2626'>"
                    + (count > 99 ? "99+" : count) + "</b></html>");
        }
    }

    /** Một mục: nền xanh nhạt và vạch trái khi đang chọn. */
    private static final class Item extends JToggleButton {

        Item(String title) {
            super(title);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 10));
            setFont(UiTheme.font(Font.PLAIN, 13));
            setForeground(UiTheme.TEXT_PRIMARY);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            addItemListener(e -> {
                setFont(UiTheme.font(isSelected() ? Font.BOLD : Font.PLAIN, 13));
                setForeground(isSelected() ? UiTheme.PRIMARY_DARK : UiTheme.TEXT_PRIMARY);
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected()) {
                g2.setColor(SELECTED_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(UiTheme.PRIMARY);
                g2.fillRoundRect(0, 7, 3, getHeight() - 14, 3, 3);
            } else if (getModel().isRollover()) {
                g2.setColor(HOVER_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
