package com.buscard.desktop.ui;

import com.buscard.common.CardConstants.RouteMode;
import com.buscard.desktop.AppContext;
import com.buscard.desktop.net.Api.Route;
import com.buscard.desktop.net.Api.Station;
import com.buscard.desktop.service.Errors;
import com.buscard.desktop.service.Inputs;
import com.buscard.desktop.service.Money;
import com.buscard.desktop.service.ServiceException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Tuyến, trạm và giá. */
public final class RoutePanel extends JPanel {

    private final AppContext app;
    private final Runnable onChanged;
    private final DataTable<Route> table = new DataTable<>(List.of(
            DataTable.number("Mã", 45, Route::routeId), DataTable.text("Số hiệu", 70, Route::code),
            DataTable.text("Tên tuyến", 200, Route::name),
            DataTable.text("Cách tính", 90, r -> modeLabel(r.mode())),
            DataTable.number("Giá cơ bản", 95, r -> Money.format(r.baseFare())),
            DataTable.number("Mỗi trạm", 80, r -> Money.format(r.farePerStation())),
            DataTable.number("Tối đa", 80, r -> Money.format(r.maxFare())),
            DataTable.number("Vé tháng", 85, r -> Money.format(r.monthlyPassPrice())),
            DataTable.number("Số trạm", 75, r -> r.stations() == null ? 0 : r.stations().size())));
    private final JTextField routeId = new JTextField(8);
    private final JTextField code = new JTextField(8);
    private final JTextField name = new JTextField(16);
    private final JComboBox<RouteMode> mode = new JComboBox<>(RouteMode.values());
    private final JTextField baseFare = new JTextField(8);
    private final JTextField perStation = new JTextField(8);
    private final JTextField maxFare = new JTextField(8);
    private final JTextField passPrice = new JTextField(8);
    private final JTextArea stations = new JTextArea(7, 20);
    private final JButton save = UiTheme.primary("Thêm tuyến", this::onSave);
    private final JButton delete = UiTheme.danger("Xóa tuyến", this::onDelete);
    private JPanel fields;
    private Route editing;

    /** {@code onChanged}: các màn hình khác phải tải lại danh sách tuyến. */
    public RoutePanel(AppContext app, Runnable onChanged) {
        this.app = app;
        this.onChanged = onChanged;
        UiTheme.screen(this);
        mode.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focus) {
                return super.getListCellRendererComponent(list, modeLabel((RouteMode) value), index, selected, focus);
            }
        });
        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.add(UiTheme.row(UiTheme.button("Làm mới", this::load),
                UiTheme.muted("Chọn một tuyến để sửa ở khung bên phải")), BorderLayout.NORTH);
        list.add(table, BorderLayout.CENTER);
        add(UiTheme.createSectionCard("Tuyến, trạm và giá vé", list), BorderLayout.CENTER);

        JPanel form = new JPanel(new BorderLayout(0, 8));
        fields = UiTheme.form("Mã tuyến (số):", routeId, "Số hiệu:", code, "Tên:", name, "Cách tính:", mode,
                "Giá cơ bản:", baseFare, "Giá mỗi trạm:", perStation, "Giá tối đa:", maxFare, "Vé tháng:", passPrice);
        routeId.setToolTipText("Số từ 1 đến 65535, ghi lên thẻ khi quẹt; không đổi được sau khi tạo");
        code.setToolTipText("Số hiệu in trên xe, ví dụ 01 hoặc 32");
        mode.addActionListener(e -> showModeFields());
        form.add(fields, BorderLayout.NORTH);
        JPanel stationBox = new JPanel(new BorderLayout(0, 4));
        stationBox.setOpaque(false);
        stationBox.add(UiTheme.muted("Trạm theo thứ tự, mỗi dòng: mã trạm; tên trạm"), BorderLayout.NORTH);
        stationBox.add(new JScrollPane(stations), BorderLayout.CENTER);
        form.add(stationBox, BorderLayout.CENTER);
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(UiTheme.row(save, UiTheme.button("Nhập mới", () -> edit(null))), BorderLayout.WEST);
        actions.add(delete, BorderLayout.EAST); // nút xóa tách xa nút lưu, chỉ hiện khi đang sửa một tuyến
        form.add(actions, BorderLayout.SOUTH);
        JPanel side = UiTheme.createSectionCard("Thêm / sửa tuyến", form);
        side.setPreferredSize(new Dimension(360, 100));
        add(side, BorderLayout.EAST);
        table.onSelect(this::edit);
        edit(null);
    }

    private static String modeLabel(RouteMode m) {
        return m == RouteMode.DISTANCE ? "Theo chặng" : "Đồng giá";
    }

    public void load() {
        change(() -> null);
    }

    private void change(Callable<?> work) {
        Async.net(this, () -> {
            work.call();
            return app.routes.refresh();
        }, routes -> {
            table.show(routes);
            edit(null);
            onChanged.run();
        });
    }

    private void edit(Route r) {
        editing = r;
        routeId.setEnabled(r == null);
        routeId.setText(r == null ? "" : String.valueOf(r.routeId()));
        code.setText(r == null ? "" : r.code());
        name.setText(r == null ? "" : r.name());
        mode.setSelectedItem(r == null ? RouteMode.FLAT : r.mode());
        baseFare.setText(r == null ? "7000" : String.valueOf(r.baseFare()));
        perStation.setText(r == null ? "0" : String.valueOf(r.farePerStation()));
        maxFare.setText(r == null ? "7000" : String.valueOf(r.maxFare()));
        passPrice.setText(r == null ? "140000" : String.valueOf(r.monthlyPassPrice()));
        stations.setText(r == null || r.stations() == null ? "" : r.stations().stream()
                .map(s -> s.stationId() + "; " + s.name()).collect(Collectors.joining("\n")));
        stations.setCaretPosition(0);
        save.setText(r == null ? "Thêm tuyến" : "Lưu thay đổi");
        delete.setVisible(r != null);
        showModeFields();
    }

    private void onSave() {
        try {
            Route r = new Route((int) id("Mã tuyến", routeId.getText()), Inputs.cardId(code.getText()),
                    required("Tên tuyến", name.getText()), (RouteMode) mode.getSelectedItem(),
                    Inputs.nonNegativeNumber("Giá cơ bản", baseFare.getText()),
                    flat() ? 0 : Inputs.nonNegativeNumber("Giá mỗi trạm", perStation.getText()),
                    flat() ? Inputs.nonNegativeNumber("Giá cơ bản", baseFare.getText())
                            : Inputs.nonNegativeNumber("Giá tối đa", maxFare.getText()),
                    Inputs.nonNegativeNumber("Giá vé tháng", passPrice.getText()), parseStations(stations.getText()));
            if (r.maxFare() < r.baseFare()) {
                throw new ServiceException("Giá tối đa không được nhỏ hơn giá cơ bản");
            }
            boolean isNew = editing == null;
            change(() -> isNew ? app.backend.createRoute(r) : app.backend.updateRoute(r));
        } catch (RuntimeException e) {
            Dialogs.error(this, Errors.describe(e));
        }
    }

    private boolean flat() {
        return mode.getSelectedItem() != RouteMode.DISTANCE;
    }

    /** Tuyến đồng giá không dùng giá mỗi trạm và giá tối đa: ẩn hai ô đó (kèm nhãn). */
    private void showModeFields() {
        if (fields == null) {
            return;
        }
        boolean distance = !flat();
        for (JTextField f : new JTextField[] {perStation, maxFare}) {
            int i = java.util.Arrays.asList(fields.getComponents()).indexOf(f);
            f.setVisible(distance);
            if (i > 0) {
                fields.getComponent(i - 1).setVisible(distance);
            }
        }
        fields.revalidate();
    }

    private static String required(String field, String text) {
        if (text.isBlank()) {
            throw new ServiceException(field + " không được để trống");
        }
        return text.trim();
    }

    /** Id được truyền dạng 2 byte trên thẻ; 0 nghĩa là không có. */
    private static long id(String field, String text) {
        long v = Inputs.nonNegativeNumber(field, text);
        if (v < 1 || v > 65_535) {
            throw new ServiceException(field + " phải từ 1 đến 65535");
        }
        return v;
    }

    static List<Station> parseStations(String text) {
        List<Station> out = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (String line : text.split("\n")) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split(";", 2);
            if (parts.length < 2 || parts[1].isBlank()) {
                throw new ServiceException("Dòng trạm phải có dạng 'mã trạm; tên trạm': " + line.trim());
            }
            int stationId = (int) id("Mã trạm", parts[0]);
            if (!seen.add(stationId)) {
                throw new ServiceException("Trùng mã trạm " + stationId);
            }
            out.add(new Station(stationId, out.size() + 1, parts[1].trim()));
        }
        if (out.size() < 2) {
            throw new ServiceException("Tuyến phải có ít nhất 2 trạm");
        }
        return out;
    }

    private void onDelete() {
        Route r = editing;
        if (r == null) {
            Dialogs.error(this, "Hãy chọn một tuyến");
        } else if (Dialogs.confirm(this, "Xóa " + r.name() + "?\nMáy quẹt và máy bán vé sẽ không còn thấy tuyến này.")) {
            change(() -> {
                app.backend.deleteRoute(r.routeId());
                return null;
            });
        }
    }
}
