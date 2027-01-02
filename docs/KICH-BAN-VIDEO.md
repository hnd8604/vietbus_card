# Kịch bản video demo VietBus Card

Kịch bản của video `vietbus-demo.mp4`: dài khoảng 4 phút 47 giây, 1920×1080, lồng tiếng nam tiếng Việt, có phụ đề sẵn trong hình, kèm phụ đề rời `vietbus-demo.srt`. Video nặng nên hai tệp này không để trong repo.

Muốn demo trực tiếp và đi đủ các ca thì dùng [KICH-BAN-DEMO.md](KICH-BAN-DEMO.md).

## Cách làm video

- **Hình:** quay trên ứng dụng thật (Desktop, Backend, PostgreSQL, thẻ JCardSim) với dữ liệu mẫu của `scripts/seed-demo.sh`. Con trỏ chuột, phóng to và phụ đề được thêm khi dựng.
- **Tiếng:** giọng nam tổng hợp *Microsoft An* có sẵn trong Windows, tạo ngay trên máy. Lời đọc dưới đây cũng dùng được nếu muốn tự thu giọng thật.
- **Bốn lượt quay:** phần 1–5, 6–8, 9 và 10–11 mỗi lượt bắt đầu từ dữ liệu mẫu mới. Vì vậy thẻ cấp lại ở phần 11 cũng mang mã `VB27H00001`; làm liền một mạch thì mã đó là `VB27H00002`.

## Dữ liệu dùng trong video

| Dùng cho | Giá trị |
|---|---|
| Tài khoản mẫu | `admin` / `admin123`, `kiosk` / `kiosk123` |
| PIN của mọi thẻ mẫu | `246810` |
| Thẻ mới (phần 2–5) | `VB27H00001`, PIN ban đầu `27100001`, đổi thành `271828` |
| Tài khoản hành khách (phần 10) | `duc.huy`, tạo ngay trong video |
| Bản sao thẻ (phần 7) | chép `cards/demo-05` thành `cards/ban_sao_05` ngay sau khi seed |
| Thẻ trắng thứ hai (phần 11) | tạo thư mục trống `cards/slot_4` trước khi mở Desktop |

## Mục lục

| Từ | Phần |
|---|---|
| 0:00 | Giới thiệu |
| 0:18 | 1. Đăng nhập và tổng quan |
| 0:31 | 2. Đăng ký hành khách, phát hành thẻ |
| 1:04 | 3. Đổi PIN lần đầu và nạp tiền |
| 1:34 | 4. Quẹt thẻ lên xe, xuống xe |
| 1:55 | 5. Vé tháng |
| 2:18 | 6. Từ chối thẻ không hợp lệ |
| 2:38 | 7. Chống thẻ sao chép |
| 2:58 | 8. Hồ sơ mã hóa và khóa PIN |
| 3:30 | 9. Mất mạng vẫn quẹt được |
| 3:45 | 10. Tài khoản hành khách |
| 4:14 | 11. Cấp lại thẻ, báo cáo, nhật ký |
| 4:37 | Kết |

## Giới thiệu (0:00–0:18)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 0:00 | Logo thẻ VIETBUS PASS và tên hệ thống | Xin chào! Đây là VietBus Card, hệ thống thẻ xe buýt thông minh dùng thẻ chip. |
| 0:05 | Sơ đồ ba khối: Thẻ chip ↔ (APDU) Ứng dụng Desktop ↔ (REST) Máy chủ | Hệ thống gồm ba phần: thẻ chip giữ ví tiền và khóa bí mật, ứng dụng đóng vai máy bán vé và máy quẹt, và máy chủ để quản lý, đối soát. |
| 0:13 | Danh sách 11 phần của video | Mọi thao tác trong video đều chạy trên ứng dụng thật, với dữ liệu mẫu của một tuần đi lại. |

## 1. Đăng nhập và tổng quan (0:18–0:31)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 0:18 | Màn đăng nhập: gõ `admin` và mật khẩu → **Đăng nhập** | Đầu tiên, mình đăng nhập bằng tài khoản quản trị. |
| 0:22 | **Tổng quan**: rê chuột qua 4 ô số liệu | Màn hình tổng quan cho biết lượt khách, doanh thu, tiền nạp hôm nay và số thẻ đang hoạt động. |
| 0:26 | Rê chuột xuống khung *Cần chú ý* | Bên dưới là những việc cần chú ý, như giao dịch bất thường và thẻ trong danh sách đen. |

## 2. Đăng ký hành khách, phát hành thẻ (0:31–1:04)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 0:31 | **Hành khách và thẻ** → **Đăng ký hành khách** | Bây giờ mình đăng ký một hành khách mới. |
| 0:34 | Họ tên gõ `Nguyễn Hoàng N4m` → **Lưu hồ sơ** → hộp báo lỗi | Nếu gõ nhầm, ví dụ họ tên có chữ số, hệ thống báo lỗi và không cho lưu. |
| 0:40 | Sửa thành `Nguyễn Hoàng Nam`, `2005-08-15`, `0912345678`, *Học sinh - Sinh viên* → **Lưu hồ sơ** | Sửa lại cho đúng, nhập ngày sinh, số điện thoại, chọn đối tượng học sinh sinh viên rồi lưu. |
| 0:47 | **Phát hành thẻ...** → chọn *Slot 3* (thẻ trắng) → **Cắm thẻ** | Tiếp theo là phát hành thẻ. Mình cắm một thẻ trắng vào khe. |
| 0:52 | **Phát hành và kích hoạt** | Khi bấm phát hành, thẻ tự sinh cặp khóa RSA ngay trên chip. Khóa riêng không bao giờ rời khỏi thẻ. |
| 0:57 | Phóng to hộp kết quả: mã thẻ `VB27H00001`, PIN ban đầu `27100001` | Mã thẻ và mã PIN ban đầu được sinh tự động, gồm năm phát hành, đối tượng và số thứ tự. |

## 3. Đổi PIN lần đầu và nạp tiền (1:04–1:33)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 1:05 | **Máy bán vé**, chọn 200.000 → **Nạp tiền vào thẻ** → máy đòi đổi PIN, nhập PIN hiện tại `27100001` | Chuyển sang máy bán vé. Thẻ mới còn dùng PIN do quầy đặt, nên phải đổi PIN trước khi nạp tiền. |
| 1:11 | PIN mới `123456` → báo *PIN quá dễ đoán* | PIN dễ đoán như 123456 sẽ bị từ chối. |
| 1:17 | Bấm nạp lại; nhập `27100001`, PIN mới `271828` hai lần | Mình chọn một mã PIN khác an toàn hơn, rồi nhập lại lần nữa để xác nhận. |
| 1:25 | Nhập `271828` → *Nạp tiền thành công*, số dư **200.000 đ** | Đổi xong, nhập PIN để nạp 200.000 đồng. Chip cộng tiền trong một thao tác nguyên tử, rút thẻ giữa chừng cũng không sai số dư. |

## 4. Quẹt thẻ lên xe, xuống xe (1:34–1:55)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 1:34 | **Máy quẹt trên xe**, chọn tuyến 01, trạm Bờ Hồ; phóng to màn hình máy quẹt | Giờ thì lên xe! Quẹt thẻ không cần PIN để đi cho nhanh. |
| 1:38 | **QUẸT LÊN XE** → trừ 3.500 đ, còn **196.500 đ** | Tuyến 01 đồng giá 7.000 đồng. Sinh viên được giảm một nửa, nên thẻ chỉ bị trừ 3.500 đồng. |
| 1:44 | Đổi sang tuyến 86, trạm Ga Hà Nội → **QUẸT LÊN XE** → trừ 0 đ | Tuyến 86 tính tiền theo chặng: lúc lên xe, thẻ chỉ ghi lại trạm, chưa trừ tiền. |
| 1:49 | Trạm Âu Cơ → **QUẸT XUỐNG XE** → trừ 6.250 đ, còn **190.250 đ** | Đến trạm Âu Cơ, quẹt xuống xe, hệ thống tính ba chặng và trừ 6.250 đồng. |

## 5. Vé tháng (1:55–2:17)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 1:56 | **Máy bán vé** → vé *Một tuyến*, tuyến 32 → **Mua / gia hạn vé tháng**, PIN `271828` → còn **110.250 đ** | Ai đi lại thường xuyên có thể mua vé tháng bằng tiền trong thẻ. Vé tuyến 32 cho sinh viên giá 80.000 đồng. |
| 2:04 | Quay lại **Máy quẹt trên xe**, tuyến 32, trạm Đại học Bách Khoa | Mua xong, mình quay lại máy quẹt và chọn tuyến 32. |
| 2:08 | **QUẸT LÊN XE** → *Đã dùng vé tháng, không trừ tiền* | Còn hạn vé tháng thì quẹt đúng tuyến không bị trừ tiền. |
| 2:11 | Đổi sang tuyến 01 → **QUẸT LÊN XE** → *TỪ CHỐI*; bấm **Trả bằng số dư** → còn **106.750 đ** | Đi sai tuyến, máy sẽ từ chối và hỏi hành khách có muốn trả bằng số dư hay không. |

## 6. Từ chối thẻ không hợp lệ (2:18–2:38)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 2:18 | **Máy quẹt trên xe**, cắm *demo-11* (VB26000011, bị khóa) | Máy quẹt cũng chặn mọi thẻ không hợp lệ. Đầu tiên là một thẻ đang bị khóa. |
| 2:22 | **QUẸT LÊN XE** → màn đỏ *TỪ CHỐI: Bị khóa* | Máy từ chối ngay, số dư không đổi. |
| 2:25 | Rút thẻ, cắm *demo-14* (VB26000014) | Tiếp theo, mình đổi sang một thẻ đã hết hạn. |
| 2:29 | **QUẸT LÊN XE** → *Thẻ đã hết hạn* | Thẻ này cũng bị từ chối. |
| 2:31 | Rút thẻ, cắm *demo-12* (VB26000012, báo mất) | Còn đây là thẻ đã được báo mất. |
| 2:35 | **QUẸT LÊN XE** → *THẺ BỊ CHẶN*, *Đã khóa chip của thẻ theo lệnh nhà phát hành* | Máy chặn lại và khóa luôn con chip. |

## 7. Chống thẻ sao chép (2:38–2:57)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 2:39 | Tuyến 01, cắm *demo-05* (thẻ thật VB26000005) | Nếu kẻ gian sao chép nguyên cả thẻ thì sao? Mình có một thẻ thật và một bản sao của nó. |
| 2:44 | **QUẸT LÊN XE** → thành công, còn **114.000 đ** | Thẻ thật quẹt trước, đi bình thường. |
| 2:46 | Rút thẻ thật, cắm *ban_sao_05* (bản sao) | Giờ đến lượt bản sao của thẻ đó. |
| 2:50 | **QUẸT LÊN XE** → *Phát hiện thẻ sao chép*: bộ đếm trên chip 12, Backend 13 | Bộ đếm giao dịch không khớp, nên máy phát hiện ngay và báo về máy chủ. |
| 2:54 | **An ninh** → tab **Danh sách đen**: có VB26000005, nguồn *Gian lận* | Mã thẻ này lập tức bị đưa vào danh sách đen. |

## 8. Hồ sơ mã hóa và khóa PIN (2:58–3:29)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 2:58 | **Máy bán vé**, *Slot 1* (VB26000001) → tab **Hồ sơ hành khách** → **Nhập PIN để xem hồ sơ**, PIN `246810` | Hồ sơ hành khách trên thẻ được mã hóa AES bằng khóa tạo từ PIN. Phải nhập đúng PIN mới xem và sửa được. |
| 3:05 | **Thay đổi thông tin** → số điện thoại `0912999888` → **Lưu thay đổi** | Mình đổi số điện thoại rồi lưu, dữ liệu được mã hóa lại và ghi xuống thẻ. |
| 3:10 | Tab *Nạp tiền và vé tháng*: nạp tiền với PIN sai `000000` hai lần → còn 2, còn 1 lần thử | Giờ mình thử nhập sai PIN. Mỗi lần sai, máy báo số lần thử còn lại. |
| 3:19 | Sai lần thứ ba → thẻ chuyển sang *Khóa do sai PIN* | Sai ba lần liên tiếp, thẻ tự khóa mười lăm phút. Càng tái phạm, thời gian chờ càng lâu. |
| 3:24 | **Thẻ đang cắm** → **Mở khóa PIN** → **Đồng ý** → còn 3/3 lần thử | Nếu cần gấp, quản trị viên xác minh đúng chủ thẻ rồi mở khóa ngay. |

## 9. Mất mạng vẫn quẹt được (3:30–3:44)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 3:30 | **Máy quẹt trên xe**, cắm *Slot 1*; tắt tiến trình Backend, trạng thái đổi thành *Mất kết nối Backend* | Xe đi vào vùng mất mạng thì sao? Mình tắt hẳn máy chủ để thử. |
| 3:35 | **QUẸT LÊN XE** → *LÊN XE THÀNH CÔNG (NGOẠI TUYẾN)*; góc trái ghi *Chờ gửi: 1* | Máy quẹt vẫn kiểm tra chữ ký của thẻ, cho lên xe và cất giao dịch vào hàng đợi. |
| 3:40 | Bật lại Backend → **Đồng bộ ngay** → *Chờ gửi: 0 · Bị từ chối: 0* | Khi có mạng trở lại, bấm đồng bộ là giao dịch được gửi lên và đối soát đầy đủ. |

## 10. Tài khoản hành khách (3:45–4:14)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 3:45 | Đăng nhập `kiosk`, **Máy bán vé**, *demo-06* (VB26000006) → tab **Tài khoản hành khách** → **Nhập PIN để mở**, PIN `246810` | Hành khách có thể mở tài khoản ngay tại quầy, xác nhận bằng thẻ và mã PIN. |
| 3:50 | Tên đăng nhập `duc.huy`, đặt mật khẩu hai lần → **Tạo tài khoản** → **Đăng xuất** | Tên đăng nhập và mật khẩu do hành khách tự đặt. |
| 3:57 | Đăng nhập `duc.huy`: **Thẻ của tôi**, số dư **111.250 đ**, tab *Lịch sử giao dịch* rồi *Chuyến đi* | Đăng nhập xong, hành khách xem được số dư, hạn thẻ, lịch sử giao dịch và chuyến đi của mình. |
| 4:04 | **Báo mất thẻ này** → **Đồng ý** → lý do `Rơi trên xe` → nhập mật khẩu → **Xác nhận** | Lỡ làm rơi thẻ, chỉ cần bấm báo mất và nhập mật khẩu. Thẻ bị chặn ngay trên hệ thống. |

## 11. Cấp lại thẻ, báo cáo, nhật ký (4:14–4:37)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 4:15 | Đăng nhập `admin`, cắm thẻ trắng *slot_4*. **Hành khách và thẻ** → tab **Thẻ**, tìm `VB26000006` → **Cấp lại...** | Quay lại vai trò quản trị, mình cấp lại thẻ cho hành khách vừa báo mất. |
| 4:22 | Lý do `Mất thẻ` → **Cấp lại thẻ** → **Đồng ý** → chuyển **111.250 đ** sang thẻ mới | Số dư được chuyển nguyên sang thẻ mới, còn thẻ cũ bị vô hiệu. |
| 4:27 | **Báo cáo**: biểu đồ lượt khách và doanh thu theo ngày, bảng theo tuyến | Báo cáo thống kê lượt khách và doanh thu theo từng tuyến, từng ngày. |
| 4:31 | **Nhật ký hệ thống**: các dòng vừa thao tác | Và mọi thao tác đều được ghi vào nhật ký hệ thống: ai làm, làm gì, lúc nào. |

## Kết (4:37–4:45)

| Từ | Trên màn hình | Lời đọc |
|---|---|---|
| 4:38 | Màn kết: *Cảm ơn bạn đã theo dõi!* | Đó là VietBus Card: đi xe nhanh, thanh toán an toàn, quản lý minh bạch. Cảm ơn các bạn đã theo dõi! |
