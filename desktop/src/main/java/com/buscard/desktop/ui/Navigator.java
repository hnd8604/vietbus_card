package com.buscard.desktop.ui;

import com.buscard.desktop.net.Api.Passenger;

/** Lối đi giữa các màn hình của Admin, do {@link MainPanel} cung cấp cho các màn hình con. */
interface Navigator {

    String DASHBOARD = "Tổng quan";
    String PASSENGERS = "Hành khách và thẻ";
    String CARD_IN_SLOT = "Thẻ đang cắm";
    String SECURITY = "An ninh";
    String REPORTS = "Báo cáo";
    String TRIPS = "Chuyến đi";
    String ROUTES = "Tuyến và giá";
    String ACCOUNTS = "Tài khoản";
    String AUDIT = "Nhật ký hệ thống";
    String MONITOR = "Hàng đợi và APDU";
    String KIOSK = "Máy bán vé";
    String TERMINAL = "Máy quẹt trên xe";
    String PORTAL = "Thẻ của tôi";

    void open(String screen);

    /** Mở "Hành khách và thẻ" và tìm {@code query}. */
    void search(String query);

    /** Mở form đăng ký hành khách mới. */
    void registerPassenger();

    /** Mở "Thẻ đang cắm" với form phát hành điền sẵn hành khách. */
    void issueFor(Passenger passenger);

    /** Mở "Thẻ đang cắm" với form cấp lại điền sẵn thẻ cũ. */
    void reissue(String oldCardId);

    /** Số việc cần chú ý cạnh tên màn hình trên thanh bên. */
    void badge(String screen, long count);
}
