# VietBus Mobile: ứng dụng hành khách (Android)

Ứng dụng Android (Kotlin + Jetpack Compose, Material 3) cho hành khách đã có tài khoản (đặc tả 11). Chỉ gọi các API
`/api/portal/**` và `/api/auth/*` của Backend; không có thao tác nào đổi số dư hay mua vé (những việc đó vẫn cần thẻ và
PIN ở máy bán vé).

## Màn hình

| Tab | Nội dung |
|---|---|
| Đăng nhập | Tên đăng nhập, mật khẩu, địa chỉ máy chủ (ẩn trong *Cài đặt máy chủ*). Không tự đăng ký: tài khoản mở tại quầy bằng thẻ + PIN. Tài khoản nhân viên bị từ chối. |
| Thẻ | Mặt thẻ (mã thẻ, trạng thái, số dư theo lần đồng bộ gần nhất, hạn thẻ), cảnh báo số dư thấp / thẻ bị khóa / đã thay thẻ, vé tháng (tuyến, hạn, số ngày còn lại), 3 chuyến gần nhất, nút **Báo mất thẻ** (xác nhận bằng mật khẩu tài khoản). Nhiều thẻ thì chọn bằng chip. |
| Lịch sử | Chuyến đi (tuyến, trạm lên/xuống, giờ, tiền vé hoặc "Vé tháng", phí quên quẹt xuống) và giao dịch có chữ ký thẻ (nạp, quẹt lên/xuống, mua vé tháng, số dư sau giao dịch), phân trang. |
| Chi tiêu | Tổng chi, số lượt, tiền đi xe, vé tháng, tiền nạp của tháng chọn; biểu đồ cột 6 tháng (chạm cột để chọn tháng) và bảng số liệu. |
| Tuyến | Tìm theo mã/tên tuyến/tên trạm; giá đã áp dụng ưu đãi của hành khách cạnh giá niêm yết; chi tiết tuyến có danh sách trạm. Dùng `GET /api/portal/routes`. |
| Tài khoản | Hồ sơ (đối tượng, ưu đãi), danh sách thẻ, đổi mật khẩu, hướng dẫn & liên hệ quầy, đăng xuất. |

## Build và test

Cần JDK 21 và Android SDK có **platform 37.2** (Compose 1.13 đòi `compileSdk` 37.2):

```bash
~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager "platforms;android-37.2"   # một lần
echo "sdk.dir=$HOME/Android/Sdk" > mobile/local.properties                    # một lần, không commit
cd mobile
./gradlew testDebugUnitTest     # test JVM: đọc JSON, ApiClient trên HTTP server giả, thống kê, nhãn
./gradlew assembleDebug         # APK: app/build/outputs/apk/debug/app-debug.apk
```

`scripts/verify.sh` chạy test mobile khi có `mobile/local.properties`, nếu không thì in "bỏ qua".

## Chạy thử

1. Bật Backend (`./run-all.sh --backend-only`). Muốn có sẵn tài khoản hành khách thì seed dữ liệu demo trước
   (`scripts/seed-demo.sh`): seed mở tài khoản `minhanh` (HSSV), `quocbao` (vé tháng tuyến 32), `minhquan` (số dư thấp),
   `thithao` (thẻ đã báo mất), cùng mật khẩu `HanhKhach#1`.
2. Cài APK lên emulator hoặc điện thoại: `adb install -r app/build/outputs/apk/debug/app-debug.apk`, hoặc mở thư mục
   `mobile/` bằng Android Studio rồi Run.
3. Địa chỉ máy chủ mặc định `http://10.0.2.2:8080` (máy chạy emulator). Điện thoại thật cùng mạng Wi-Fi: mở *Cài đặt
   máy chủ* và nhập `http://<IP máy chạy Backend>:8080`.

Backend demo chạy HTTP thường nên app cho phép cleartext (`res/xml/network_security_config.xml`); triển khai thật phải
dùng HTTPS. Token đăng nhập lưu trong SharedPreferences riêng của app, không lưu mật khẩu; token hết hạn hoặc bị thu hồi
(đổi mật khẩu nơi khác, Admin khóa tài khoản) thì app quay về màn đăng nhập.

## Cấu trúc

- `data/`: `ApiClient` (HttpURLConnection + org.json, không thêm thư viện mạng), `PortalJson`, model, `SessionStore`.
- `domain/SpendingStats`: tổng hợp chi tiêu theo tháng từ bản ghi giao dịch.
- `ui/`: `AppViewModel` (trạng thái, gọi mạng trên Dispatchers.IO), `VietBusApp` (thanh điều hướng 5 tab), `screens/`,
  `theme/` (cùng bảng màu Sky/Slate với Desktop).
