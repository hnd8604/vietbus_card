# Học Backend để trả lời cô giáo

Tài liệu ôn tập cho người phụ trách phần Backend. Đọc xong bạn cần làm được ba việc: nói được Backend làm gì trong 1 phút, kể được 5 luồng chính không nhìn giấy, và mở đúng tệp khi cô hỏi "đoạn đó nằm ở đâu".

**Nếu chỉ còn ít thời gian:** học mục 1, 4 và 7. Nếu còn đúng 10 phút: mục 1 và mục 10.

| Mục | Nội dung |
|---|---|
| [1](#1-bài-nói-1-phút) | Bài nói 1 phút |
| [2](#2-kiến-trúc-và-đường-đi-của-một-yêu-cầu) | Kiến trúc, đường đi của một yêu cầu |
| [3](#3-cơ-sở-dữ-liệu) | Cơ sở dữ liệu |
| [4](#4-năm-luồng-phải-thuộc) | Năm luồng phải thuộc |
| [5](#5-đối-soát-các-cờ-bất-thường) | Đối soát: các cờ bất thường |
| [6](#6-giao-dịch-csdl-và-xử-lý-đồng-thời) | Giao dịch CSDL và xử lý đồng thời |
| [7](#7-câu-hỏi-cô-có-thể-hỏi) | Câu hỏi cô có thể hỏi, kèm câu trả lời |
| [8](#8-demo-backend-bằng-lệnh) | Demo Backend bằng lệnh |
| [9](#9-điểm-yếu-nên-chủ-động-nói) | Điểm yếu nên chủ động nói |
| [10](#10-tra-nhanh-trước-giờ-trả-lời) | Tra nhanh: con số, mã lỗi, tệp |
| [11](#11-tự-kiểm-tra) | Tự kiểm tra |

---

## 1. Bài nói 1 phút

> Backend là máy chủ trung tâm của hệ thống, viết bằng Spring Boot 3 và Java 21, lưu dữ liệu ở PostgreSQL. Ứng dụng Desktop gọi Backend qua REST, dữ liệu JSON.
>
> Backend làm bốn việc. Một là **quản lý** hành khách, thẻ, danh sách đen, tuyến, giá và tài khoản. Hai là **ký lệnh**: thẻ chỉ cho nạp tiền hay mua vé khi lệnh có chữ ký RSA của bên phát hành, và khóa riêng đó chỉ Backend giữ. Ba là **đối soát**: mỗi lần nạp tiền hay quẹt thẻ, thẻ tạo một bản ghi có chữ ký của nó, Backend kiểm tra chữ ký, bộ đếm, số dư, giá vé, và tự đưa thẻ gian lận vào danh sách đen. Bốn là **báo cáo** lượt khách, doanh thu và nhật ký hệ thống.
>
> Nguyên tắc xuyên suốt là **Backend không tin số liệu máy tự khai**. Số dư ở Backend chỉ đổi theo bản ghi có chữ ký của thẻ.

Câu in đậm cuối cùng là ý quan trọng nhất. Khi bí, hãy quay về nó, vì hầu hết thiết kế của Backend đều sinh ra từ đó.

**Ba thành phần, ai làm gì:**

| | Thẻ (applet) | Desktop | Backend |
|---|---|---|---|
| Giữ tiền | Số dư thật nằm trên chip | Không giữ | Giữ bản sao đã đối soát |
| Kiểm tra PIN | Có, chip tự kiểm tra | Chỉ chuyển PIN tới thẻ | Không lưu PIN; chỉ kiểm tra bằng chứng thẻ ký |
| Giá vé | Trừ đúng số tiền máy gửi | Tính giá khi quẹt | Tính lại để đối soát |
| Khóa bí mật | Khóa riêng của thẻ | Không có | Khóa riêng của bên phát hành |

---

## 2. Kiến trúc và đường đi của một yêu cầu

### Các gói mã nguồn

Mã nằm ở [backend/src/main/java/com/buscard/backend/](../backend/src/main/java/com/buscard/backend/), chia theo **kiến trúc phân tầng**:

| Gói | Vai trò | Ví dụ |
|---|---|---|
| `api/` | Controller: nhận JSON, kiểm tra dữ liệu vào, trả JSON. Không chứa nghiệp vụ | `CardController`, `TransactionController` |
| `service/` | Toàn bộ nghiệp vụ | `TransactionService`, `IssuerService`, `CardService` |
| `repo/` | Truy vấn CSDL bằng Spring Data JPA | `CardRepository` |
| `domain/` | Entity, mỗi lớp là một bảng | `CardEntity`, `TransactionEntity` |
| `security/` | Đăng nhập, token, phân quyền, mã hóa khóa | `SecurityConfig`, `AuthService`, `KeyVault` |

Backend còn dùng chung module `common` với Desktop: định dạng bản ghi 40 byte (`TxRecord`), hàm RSA (`RsaKeys`), quy tắc dữ liệu hành khách (`PassengerRules`). Nhờ vậy hai bên không thể hiểu khác nhau.

### Một yêu cầu đi qua những đâu

```mermaid
flowchart LR
    A[Desktop] --> B[BodySizeLimitFilter<br/>quá 1 MB: 413]
    B --> C[BearerTokenFilter<br/>token thành CurrentUser]
    C --> D[SecurityConfig<br/>401 / 403 theo vai trò]
    D --> E[HolderSessionInterceptor<br/>máy bán vé cần phiên chủ thẻ]
    E --> F[Controller<br/>dữ liệu sai: 400]
    F --> G[Service<br/>nghiệp vụ, giao dịch]
    G --> H[(PostgreSQL)]
```

Lỗi nghiệp vụ được ném bằng `ApiException(mã HTTP, câu tiếng Việt)`. [RestExceptionHandler](../backend/src/main/java/com/buscard/backend/api/RestExceptionHandler.java) bắt ở một chỗ và luôn trả dạng `{"error":"..."}`.

### Vì sao chọn các công nghệ này

- **Spring Boot**: có sẵn web server, bảo mật, JPA, kiểm tra dữ liệu. Cùng ngôn ngữ Java với applet và Desktop nên dùng chung được module `common`.
- **PostgreSQL**: dữ liệu về tiền cần giao dịch ACID và khóa dòng `SELECT ... FOR UPDATE`.
- **JPA/Hibernate**: ánh xạ lớp Java sang bảng, truy vấn có tham số nên tránh được SQL injection.
- **H2** chỉ dùng cho test tự động, chạy trong RAM. Chạy thật luôn là PostgreSQL.

---

## 3. Cơ sở dữ liệu

Có 19 entity. Chỉ cần nhớ 8 bảng chính:

| Bảng | Lưu gì | Điểm đáng nói |
|---|---|---|
| `passengers` | Họ tên, ngày sinh, số điện thoại, đối tượng | Ảnh tách sang `passenger_photos` |
| `cards` | Mã thẻ, khóa công khai của thẻ, trạng thái, số dư, vé tháng, bộ đếm cuối | `public_key_hash` là duy nhất: hai thẻ không thể chung khóa |
| `transactions` | Bản ghi gốc (hex), chữ ký, số tiền, số dư sau, cờ bất thường | Duy nhất theo `(card_id, tx_counter)` |
| `trips` | Chuyến đi, ghép từ các lần quẹt lên/xuống | Suy ra từ `transactions`, dựng lại được |
| `top_up_vouchers` | "Phiếu": mỗi lần Backend ký nạp tiền hoặc bán vé | Dùng để phát hiện nạp tiền trái phép |
| `blacklist` | Thẻ bị chặn, lý do, nguồn | Mỗi thẻ một mục |
| `app_users` | Tài khoản, mật khẩu băm BCrypt, vai trò | |
| `audit_logs` | Ai làm gì, lúc nào, thành công hay không | |

Nhóm bảng phụ: `auth_tokens` (phiên đăng nhập), `holder_sessions` (phiên chủ thẻ), `card_challenges` (chuỗi thử thách), `issuer_keys` (khóa bên phát hành), `bus_routes` + `route_stations`, `route_versions` (lịch sử giá), `card_category_history` (lịch sử đối tượng), `card_id_counters` (số thứ tự mã thẻ), `system_settings`.

### Hai loại trạng thái của thẻ

Đây là chỗ dễ nhầm, và cô dễ hỏi:

- `state`: trạng thái **trên chip** (`PERSONALIZED`, `ACTIVE`, `LOCKED`, `REVOKED`).
- `adminStatus`: trạng thái **quản trị** ở Backend (`NORMAL`, `LOCKED`, `LOST`, `REVOKED`, `REPLACED`).
- `status`: **tính ra** từ hai cái trên và hạn thẻ, hàm [`CardService.statusOf`](../backend/src/main/java/com/buscard/backend/service/CardService.java#L203). Không lưu trong CSDL.

Cần hai loại vì khi khách báo mất, Backend phải chặn thẻ **ngay**, trong khi con chip đang ở chỗ khác và chưa thể cập nhật.

---

## 4. Năm luồng phải thuộc

### Luồng 1. Đăng nhập và phân quyền

1. Desktop gửi `POST /api/auth/login`.
2. [`LoginThrottle`](../backend/src/main/java/com/buscard/backend/security/LoginThrottle.java) kiểm tra: sai 5 lần liên tiếp thì khóa tên đó 5 phút, trả 429.
3. So mật khẩu với bản băm **BCrypt**.
4. Đúng thì sinh **token ngẫu nhiên 32 byte**, hạn 12 giờ. CSDL chỉ lưu **SHA-256 của token**.
5. Các lần sau Desktop gửi `Authorization: Bearer <token>`. [`SecurityConfig`](../backend/src/main/java/com/buscard/backend/security/SecurityConfig.java) xét vai trò; đường dẫn nào không liệt kê thì mặc định chỉ ADMIN.

Bốn vai trò: `ADMIN`, `KIOSK` (máy bán vé), `TERMINAL` (máy quẹt), `PASSENGER` (hành khách, chỉ vào `/api/portal/**`).

### Luồng 2. Phát hành thẻ

1. Admin tạo hành khách: `POST /api/passengers`.
2. Xin mã thẻ: `POST /api/cards/next-id`, ví dụ `VB26H00042` = VietBus, năm 2026, **H**ọc sinh sinh viên, thẻ thứ 42 của năm.
3. Thẻ **tự sinh cặp khóa RSA trên chip**. Desktop chỉ đọc được khóa công khai.
4. Desktop nạp vào thẻ khóa công khai của Backend (bên phát hành), mã thẻ, hạn thẻ, PIN ban đầu.
5. `POST /api/cards` đăng ký khóa công khai của thẻ. Trùng mã thẻ hoặc trùng khóa: 409.

Sau bước này **hai bên giữ khóa công khai của nhau**: Backend kiểm tra được chữ ký của thẻ, thẻ kiểm tra được chữ ký của Backend. Các luồng sau đều dựa vào điều này.

### Luồng 3. Chứng minh đã nhập đúng PIN (phiên chủ thẻ)

Vấn đề: PIN được kiểm tra trên chip. Làm sao Backend biết máy bán vé không nói dối là "khách đã nhập PIN rồi"?

1. Máy lấy **chuỗi thử thách** 16 byte ngẫu nhiên: `GET /api/cards/{id}/challenge` (hạn 2 phút, dùng một lần).
2. Khách nhập PIN. Thẻ **chỉ ký** lệnh `INTERNAL_AUTH P1=01` khi PIN đã đúng.
3. Máy gửi chữ ký: `POST /api/cards/{id}/holder-session`.
4. Backend kiểm tra bằng khóa công khai của thẻ, rồi mở phiên **10 phút** chỉ cho thẻ đó. Máy gửi kèm header `X-Card-Session`.

Không có phiên này, máy bán vé không xem được hồ sơ hay lịch sử của ai (403). Mã: [`CardAuthService.openHolderSession`](../backend/src/main/java/com/buscard/backend/service/CardAuthService.java#L85).

### Luồng 4. Nạp tiền

Luồng hay nhất để trình bày, vì có đủ cả hai chiều chữ ký.

```mermaid
sequenceDiagram
    participant T as Thẻ
    participant M as Máy bán vé
    participant B as Backend
    M->>T: VERIFY_PIN
    M->>T: GET_CHALLENGE
    T-->>M: chuỗi ngẫu nhiên của thẻ
    M->>B: POST /api/issuer/sign (mã thẻ, lệnh, chuỗi, số tiền + giờ)
    B->>B: kiểm tra vai trò, thẻ, số tiền; lưu phiếu
    B-->>M: chữ ký của bên phát hành
    M->>T: TOP_UP + chữ ký
    T->>T: kiểm tra chữ ký, cộng tiền, tăng bộ đếm
    T-->>M: bản ghi 40 byte + chữ ký của thẻ
    M->>B: POST /api/transactions
    B->>B: kiểm tra chữ ký, khớp phiếu, cập nhật số dư
```

- Backend ký trên `chuỗi thử thách ‖ mã thẻ ‖ mã lệnh ‖ dữ liệu`. Vì vậy chữ ký **không dùng lại được**, không dùng cho thẻ khác, không dùng cho lệnh khác, không sửa được số tiền.
- Mỗi lần ký, Backend lưu một **phiếu**. Bản ghi nạp tiền nào không khớp phiếu chưa dùng (cùng thẻ, số tiền, phút) là nạp trái phép.
- Mã: [`IssuerService.signCommand`](../backend/src/main/java/com/buscard/backend/service/IssuerService.java#L124) và [`TopUpVoucherService`](../backend/src/main/java/com/buscard/backend/service/TopUpVoucherService.java).

### Luồng 5. Quẹt thẻ và đối soát

Tiền được trừ **trên chip**. Khi có mạng, máy quẹt hỏi Backend để xác minh thẻ (danh sách đen, bộ đếm) rồi gửi bản ghi lên ngay. Khi mất mạng, máy vẫn cho quẹt với thẻ từng xác minh, xếp bản ghi vào hàng đợi và gửi sau. Backend xử lý ở [`TransactionService.recordTransaction`](../backend/src/main/java/com/buscard/backend/service/TransactionService.java#L94):

1. **Kiểm tra chữ ký** bằng khóa công khai đã đăng ký. Sai: 403.
2. **Khóa dòng thẻ** trong CSDL, để các bản ghi của cùng một thẻ xử lý lần lượt.
3. **Kiểm tra trùng bộ đếm.** Gửi lại y hệt: trả bản cũ, không tính hai lần. Cùng bộ đếm mà khác nội dung: thẻ bị sao chép, trả 409 và vào danh sách đen.
4. **So với bản ghi liền trước và liền sau**: số dư có khớp không, có thiếu bộ đếm không.
5. **Khớp phiếu** nếu là nạp tiền hoặc mua vé.
6. **Cập nhật số dư** chỉ khi bộ đếm lớn hơn bộ đếm cuối.
7. **Dựng lại vé tháng và chuyến đi** theo thứ tự bộ đếm, rồi **tính lại giá vé** và so với số tiền đã trừ.
8. Có dấu hiệu gian lận nặng thì đưa vào **danh sách đen**.

**Ví dụ bằng số** (đã chạy thật với Backend của dự án, tuyến 01 giá 7.000 đ):

| Thứ tự gửi | Bản ghi | Backend trả | Số dư ở Backend |
|---|---|---|---|
| 1 | Bộ đếm 1: nạp 50.000 | 200, không có cờ | 50.000 |
| 2 | Gửi lại y hệt bộ đếm 1 | 200, trả bản cũ | 50.000 |
| 3 | Bộ đếm **3**: quẹt, còn 36.000 | 200, cờ `COUNTER_GAP` vì thiếu số 2 | 36.000 |
| 4 | Bộ đếm **2** đến muộn: quẹt, còn 43.000 | 200, cờ của số 3 **tự gỡ** | vẫn 36.000 |
| 5 | Bộ đếm 2 nhưng khác trạm, chữ ký hợp lệ | **409**, thẻ vào danh sách đen `FRAUD` | 36.000 |
| 6 | Xin ký nạp thêm tiền | **409** "Thẻ trong danh sách đen" | 36.000 |

Học thuộc bảng này. Nó trả lời được cùng lúc ba câu: gửi trùng, mất mạng, thẻ sao chép.

---

## 5. Đối soát: các cờ bất thường

Chia làm hai nhóm, vì **không phải sai lệch nào cũng là gian lận**:

| Tự đưa vào danh sách đen | Ý nghĩa |
|---|---|
| (409, trùng bộ đếm) | Hai bản ghi khác nhau cùng bộ đếm: thẻ bị sao chép |
| `BALANCE_MISMATCH` | Số dư không khớp bản ghi liền kề |
| `UNAUTHORIZED_TOP_UP`, `UNAUTHORIZED_PASS` | Nạp tiền, mua vé không có phiếu |
| `UNKNOWN_STOP` | Tuyến hoặc trạm không tồn tại |
| `PASS_NOT_FOUND` | Đi bằng vé tháng không có thật (trừ lệch giờ nhỏ thì chỉ gắn cờ) |
| `FARE_MISMATCH` khi trả **thấp hơn mọi giá** có thể | Thu thiếu tiền |

| Chỉ gắn cờ để Admin xem | Ý nghĩa |
|---|---|
| `COUNTER_GAP` | Thiếu bản ghi trước đó, tự gỡ khi bù đủ |
| `COUNTER_GAP_STALE` | Thiếu quá 72 giờ mà thẻ vẫn có giao dịch mới |
| `FUTURE_TIME`, `TIME_REGRESSION` | Giờ của máy sai: ở tương lai, hoặc lùi quá 24 giờ |
| `BLACKLISTED_CARD` | Giao dịch của thẻ đang bị chặn |
| `PASS_PRICE_MISMATCH` | Giá hoặc hạn vé tháng không đúng |
| `FARE_MISMATCH` ở mức nhẹ | Sai giá nhưng có thể do đổi giá, đổi đối tượng |

**Giá được xét theo lịch sử, không theo bảng giá hôm nay.** Máy quẹt mất mạng có thể còn dùng bảng giá cũ, nên Backend chấp nhận mọi phiên bản giá có hiệu lực trong khoảng 30 ngày trước đến 24 giờ sau. Nhờ vậy khách trung thực không bị chặn oan khi Admin đổi giá.

### Công thức giá ([FareService](../backend/src/main/java/com/buscard/backend/service/FareService.java))

- Đồng giá: `giá cơ bản × %đối tượng`
- Theo chặng: `min(giá trần, giá cơ bản + số trạm × giá mỗi trạm) × %đối tượng`
- Quên quẹt xuống: phạt `giá trần × %đối tượng`

| Đối tượng | Vé lượt | Vé tháng |
|---|---|---|
| Thông thường | 100% | 100% |
| HSSV | 50% | 50% |
| Người cao tuổi, khuyết tật | Miễn phí | 50% |

Ví dụ: sinh viên đi tuyến 86 từ Ga Hà Nội đến Long Biên, 2 trạm: `(5.000 + 2 × 2.500) × 50% = 5.000 đ`. Quên quẹt xuống bị phạt `20.000 × 50% = 10.000 đ`.

---

## 6. Giao dịch CSDL và xử lý đồng thời

Phần này cô hay hỏi để phân biệt "chạy được" với "hiểu".

- **Khóa dòng (pessimistic lock).** Mọi thao tác thay đổi thẻ đều bắt đầu bằng [`findForUpdate`](../backend/src/main/java/com/buscard/backend/repo/CardRepository.java#L16), tức `SELECT ... FOR UPDATE`. Hai yêu cầu cùng một thẻ phải chờ nhau; hai thẻ khác nhau chạy song song bình thường.
- **Ràng buộc trong CSDL là lớp bảo vệ cuối.** Duy nhất theo `(card_id, tx_counter)`, theo khóa công khai của thẻ, theo hành khách của tài khoản. Nếu tranh chấp vẫn lọt qua, CSDL báo lỗi và Backend trả 409.
- **Nhật ký và thay đổi cùng một giao dịch.** [`AuditService.audited`](../backend/src/main/java/com/buscard/backend/service/AuditService.java#L41) chạy nghiệp vụ và ghi nhật ký trong một giao dịch: cùng thành công hoặc cùng hủy. Khi bị từ chối, nhật ký được ghi ở giao dịch **riêng** (`REQUIRES_NEW`) nên không mất khi rollback.
- **Bằng chứng gian lận phải được lưu.** Khi trùng bộ đếm, Backend commit việc đưa thẻ vào danh sách đen **rồi mới** trả lỗi 409. Nếu ném lỗi bên trong giao dịch, việc chặn thẻ sẽ bị rollback.
- **Thử thách dùng một lần.** Kiểm tra và xóa nằm trong một câu `DELETE ... WHERE`. Xóa được 1 dòng là hợp lệ, nên hai yêu cầu song song không thể cùng dùng một chuỗi.

---

## 7. Câu hỏi cô có thể hỏi

### Tổng quan

**Backend có vai trò gì, bỏ đi được không?**
Quẹt thẻ thì tạm thời vẫn chạy được khi mất Backend, vì tiền nằm trên chip. Nhưng nạp tiền, mua vé tháng, phát hành thẻ cần chữ ký của bên phát hành nên phải có Backend. Không có Backend cũng không phát hiện được thẻ sao chép và không có báo cáo.

**Sao không tách microservice?**
Hệ thống nhỏ, và nạp tiền, phiếu, số dư cần nằm trong cùng một giao dịch CSDL. Tách ra phải xử lý giao dịch phân tán, phức tạp hơn mà không có lợi. Mã đã chia gói rõ nên sau này tách được.

**Controller và Service khác nhau thế nào?**
Controller chỉ đổi JSON thành lời gọi hàm và ngược lại. Nghiệp vụ ở Service. Ví dụ hàm `reportLost` được dùng chung cho Admin khóa tại quầy và hành khách tự báo mất qua tài khoản.

### Số dư và đối soát

**Số dư thật nằm ở đâu, thẻ hay Backend?**
Trên thẻ. Backend giữ bản sao đã đối soát, cập nhật theo bản ghi có chữ ký thẻ. Nhờ vậy khi mất thẻ vẫn biết số tiền để chuyển sang thẻ mới.

**Máy bán vé gửi lên số dư giả thì sao?**
Không có API nào nhận số dư. API `/sync` chỉ nhận trạng thái chip. Số dư nằm trong bản ghi 40 byte do thẻ ký, sửa một byte là chữ ký sai và Backend trả 403.

**Mất mạng giữa chừng, bản ghi tới muộn hoặc sai thứ tự thì sao?**
Backend vẫn nhận. Nó dùng bộ đếm chứ không dùng thứ tự đến. Thiếu thì gắn `COUNTER_GAP`, bù đủ thì tự gỡ. Chuyến đi và vé tháng luôn được dựng lại theo thứ tự bộ đếm nên kết quả như nhau. (Kể ví dụ ở Luồng 5.)

**Gửi trùng một giao dịch thì có bị trừ tiền hai lần không?**
Không. Bộ đếm và nội dung giống hệt thì Backend trả lại bản cũ. Tính chất này gọi là **idempotent**, nên máy cứ gửi lại khi chưa chắc đã thành công.

**Phát hiện thẻ sao chép bằng cách nào?**
Hai thẻ giống nhau sẽ có cùng bộ đếm. Khi cả hai cùng quẹt, sẽ có hai bản ghi khác nhau cùng số bộ đếm, Backend phát hiện và chặn. Ngoài ra, nếu thẻ báo bộ đếm thấp hơn mức Backend đã biết thì đó là thẻ bị quay lui, máy quẹt gửi `fraud-report` kèm chữ ký làm bằng chứng.

**Vậy bản sao có dùng được lần nào không?**
Có thể được vài lượt khi máy mất mạng, vì phải có hai bản ghi mâu thuẫn mới phát hiện được. Đây là giới hạn chung của hệ thống cho quẹt ngoại tuyến. Hệ thống giảm rủi ro bằng cách chỉ cho quẹt ngoại tuyến với thẻ mà máy đó đã từng xác minh khi có mạng.

**Có người nạp lậu vào thẻ, Backend có ghi nhận số dư đó không?**
Backend ghi đúng những gì chip đang có vì bản ghi có chữ ký thẻ, nhưng gắn `UNAUTHORIZED_TOP_UP`, đưa thẻ vào danh sách đen, không tính vào tổng tiền nạp, và không cho cấp lại thẻ khi chưa xử lý vụ gian lận.

### Bảo mật

**Vì sao dùng RSA mà không dùng khóa đối xứng?**
Với khóa đối xứng, mọi máy quẹt phải giữ khóa bí mật, lộ một máy là làm giả được thẻ. Với RSA, máy quẹt và Backend chỉ cần khóa công khai của thẻ; khóa riêng không rời chip.

**Chữ ký số khác mã hóa thế nào?**
Mã hóa để người khác không đọc được. Chữ ký để chứng minh ai tạo ra và nội dung không bị sửa. Bản ghi giao dịch không cần giấu, chỉ cần không giả được, nên dùng chữ ký `SHA256withRSA`.

**Khóa riêng của Backend lưu ở đâu?**
Trong bảng `issuer_keys`, đã mã hóa **AES-256-GCM**. Khóa chủ để giải mã nằm ngoài CSDL: biến môi trường `BUSCARD_MASTER_KEY` hoặc tệp `data/master.key`. Lộ riêng CSDL thì không lấy được khóa. Mã: [`KeyVault`](../backend/src/main/java/com/buscard/backend/security/KeyVault.java).

**Sao dùng GCM mà không dùng CBC?**
GCM vừa mã hóa vừa kiểm tra toàn vẹn. Bản mã bị sửa hoặc sai khóa thì giải mã báo lỗi, thay vì trả ra dữ liệu rác.

**Sao không dùng JWT?**
JWT không thu hồi ngay được trước khi hết hạn, trừ khi lưu thêm danh sách chặn. Ở đây khi khóa nhân viên hay đổi mật khẩu cần thu hồi phiên **ngay**, nên dùng token ngẫu nhiên lưu trong CSDL. Đổi lại mỗi yêu cầu tốn thêm truy vấn CSDL.

**Sao mật khẩu dùng BCrypt còn token dùng SHA-256?**
Mật khẩu do người đặt, dễ đoán, nên cần hàm băm **chậm** và có salt để chống dò. Token là 32 byte ngẫu nhiên, không đoán được, nên băm nhanh là đủ và kiểm tra được ở mọi yêu cầu.

**Backend có biết PIN của khách không?**
Backend không lưu PIN. PIN được kiểm tra trên chip; Backend chỉ nhận chữ ký chứng minh PIN đúng. Có một ngoại lệ nên nói thật: khi Admin đặt lại PIN, PIN mới nằm trong dữ liệu gửi lên để Backend ký. Backend ký xong không lưu, và nhật ký cố ý không ghi dữ liệu này.

**Backend có bắt buộc nhập PIN khi nạp tiền không?**
Việc này do chip bắt buộc: lệnh `TOP_UP` và `BUY_PASS` bị từ chối nếu chưa nhập PIN trong phiên. Backend bảo đảm phần còn lại: máy bán vé muốn xem hồ sơ, lịch sử phải có phiên chủ thẻ.

**Khóa PIN 15 phút do ai tính giờ?**
Backend, vì chip không có đồng hồ và giờ của máy không đáng tin. Các bậc là 15 phút, 1 giờ, 24 giờ, từ lần thứ tư chỉ Admin mở được. Hết giờ Backend mới ký lệnh mở khóa. Mã: [`PinLockPolicy`](../backend/src/main/java/com/buscard/backend/service/PinLockPolicy.java).

**Chống SQL injection thế nào?**
Mọi truy vấn qua JPA đều có tham số, không ghép chuỗi dữ liệu người dùng vào câu lệnh.

**Sao tắt CSRF, có nguy hiểm không?**
CSRF lợi dụng việc trình duyệt tự gửi cookie. Backend không dùng cookie, token phải được gắn bằng tay vào header, nên không có gì để lợi dụng.

**Nhân viên máy bán vé có tự nạp tiền khống được không?**
Máy bán vé được phép xin ký nạp từ 1.000 đến 5.000.000 đ, nên về kỹ thuật nhân viên có thể bấm nạp mà không thu tiền mặt. Backend không biết việc thu tiền ngoài đời, nhưng mỗi lần ký đều có nhật ký ghi tài khoản nào, thẻ nào, bao nhiêu, nên đối chiếu được với két cuối ca.

### Nghiệp vụ

**Cấp lại thẻ mất thì tiền đi đâu?**
Thẻ cũ thành `REPLACED` và vào danh sách đen. Thẻ mới có `pendingTransfer` bằng số dư đã đối soát. Backend ký một lệnh nạp đặc biệt loại `TRANSFER` đúng số tiền đó. Nhận xong bản ghi thì `pendingTransfer` về 0 và các phiếu chuyển còn lại bị hủy, nên không chuyển được hai lần. Khoản này không tính là tiền nạp mới.

**Sao tiền nạp không tính là doanh thu?**
Tiền nạp vẫn là tiền của khách. Chỉ khi khách đi xe, mua vé tháng hoặc bị phạt thì mới là doanh thu.

**Xóa tuyến thì lịch sử có mất không?**
Tuyến đã có giao dịch thì không cho xóa (409). Mỗi lần sửa giá được lưu thành một phiên bản trong `route_versions`, nên bản ghi cũ được xét theo giá cũ.

**Hành khách đăng nhập tài khoản thì làm được gì?**
Chỉ xem thẻ của mình và tự báo mất. Không API nào trong `/api/portal` đổi được số dư. Xem thẻ người khác trả 404 giống như thẻ không tồn tại, để không dò được mã thẻ.

### Test

**Kiểm thử Backend thế nào?**
Module Backend có 389 ca test tự động, lần chạy gần nhất (30/12/2026) không có ca lỗi, 1 ca được bỏ qua. Phần lớn gọi API thật qua Spring Boot với H2 trong RAM, dùng khóa RSA thật để ký bản ghi. Đồng hồ được tiêm vào qua `Clock` nên test được "sau 15 phút" mà không phải chờ.

**H2 khác PostgreSQL, test có đáng tin không?**
H2 chạy ở chế độ tương thích PostgreSQL và truy vấn đi qua JPA nên phần lớn hành vi giống nhau, nhưng không giống hoàn toàn. Tốt hơn nữa là dùng Testcontainers để test trên PostgreSQL thật.

---

## 8. Demo Backend bằng lệnh

Dùng khi cô muốn thấy Backend chạy riêng, không qua giao diện. Cách chạy hệ thống xem [CACH-CHAY.md](CACH-CHAY.md).

**Chuẩn bị:** mở Docker Desktop, chạy `.\run-all.bat -BackendOnly`, rồi mở một cửa sổ **PowerShell khác** và dán khối này:

```powershell
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$url = 'http://localhost:8080'
function Goi($method, $path, $body, $token) {
    $h = @{}; if ($token) { $h.Authorization = "Bearer $token" }
    $p = @{ Uri = "$url$path"; Method = $method; Headers = $h; UseBasicParsing = $true }
    if ($body) {
        $p.Body = [Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json))
        $p.ContentType = 'application/json'
    }
    try { $r = Invoke-WebRequest @p; $code = $r.StatusCode; $s = $r.RawContentStream }
    catch {
        if (-not $_.Exception.Response) { throw }
        $code = [int]$_.Exception.Response.StatusCode
        $s = $_.Exception.Response.GetResponseStream()
    }
    if ($s.CanSeek) { $s.Position = 0 }
    $text = (New-Object IO.StreamReader($s, [Text.Encoding]::UTF8)).ReadToEnd()
    Write-Host "$code  $($text -replace '"token":"[^"]+"', '"token":"***"')"
    $global:kq = if ($text) { $text | ConvertFrom-Json }
}
Goi POST '/api/auth/login' @{username='kiosk'; password='kiosk123'}; $kiosk = $kq.token
Goi POST '/api/auth/login' @{username='admin'; password='admin123'}; $admin = $kq.token
```

Nếu đã đổi mật khẩu của hai tài khoản này thì sửa lại hai dòng cuối.

**Các bước demo và điều cần nói:**

```powershell
# 1. Không có token: 401
Goi GET '/api/routes'

# 2. Đúng người nhưng sai vai trò: máy bán vé không được xem danh sách thẻ, 403
Goi GET '/api/cards' $null $kiosk

# 3. Dữ liệu sai bị Backend chặn, không chỉ giao diện chặn: 400
Goi POST '/api/passengers' @{fullName='Nguyen Van 1'; dateOfBirth='2004-05-01'; phone='0912345678'; category='STUDENT'} $admin

# 4. Giá vé sinh viên, tuyến 86, đi 2 trạm: 5000
Goi GET '/api/fares/quote?routeId=86&category=STUDENT&fromStationId=8601&toStationId=8603' $null $kiosk

# 5. Dò mật khẩu: 5 lần 401, lần thứ 6 là 429
1..6 | ForEach-Object { Goi POST '/api/auth/login' @{username='thu-do-mat-khau'; password='sai'} }
```

**Bước ấn tượng nhất: làm giả giao dịch nạp 50.000 đ.** Cần ít nhất một thẻ đã phát hành. Lệnh tự tạo một bản ghi đúng định dạng 40 byte nhưng không có khóa riêng của thẻ để ký:

```powershell
Goi GET '/api/cards?size=1' $null $admin; $cardId = $kq.items[0].cardId
$raw = New-Object byte[] 40
[Text.Encoding]::ASCII.GetBytes($cardId).CopyTo($raw, 0)      # mã thẻ
$raw[19] = 99; $raw[20] = 1                                    # bộ đếm 99, loại: nạp tiền
$raw[23] = 0xC3; $raw[24] = 0x50                               # số tiền 50.000
$raw[27] = 0xC3; $raw[28] = 0x50                               # số dư sau 50.000
$raw[33] = 0x07; $raw[34] = 0xEA; $raw[35] = 12; $raw[36] = 1  # ngày 01/12/2026
$sig = New-Object byte[] 128                                   # chữ ký giả
Goi POST '/api/transactions' @{rawBase64=[Convert]::ToBase64String($raw); signatureBase64=[Convert]::ToBase64String($sig)} $kiosk
Goi GET '/api/audit-logs?action=TX_BAD_SIGNATURE&size=1' $null $admin
```

Kết quả: **403 "Chữ ký thẻ không hợp lệ cho giao dịch 99"**, và dòng cuối cho thấy lần thử đã nằm trong nhật ký. Câu nên nói: *"Kể cả có tài khoản máy bán vé hợp lệ và biết đúng định dạng, không có khóa riêng trong chip thì không tạo được giao dịch."*

---

## 9. Điểm yếu nên chủ động nói

Nói trước khi cô tìm ra thì được đánh giá là hiểu hệ thống. Mỗi ý gồm điểm yếu và hướng sửa.

1. **Thông tin hành khách trong CSDL Backend chưa mã hóa.** Mã hóa AES bằng khóa từ PIN áp dụng cho dữ liệu **trên thẻ**. Backend lưu dạng rõ vì Admin cần tìm theo tên, số điện thoại và ghi lại hồ sơ lên thẻ khi đặt lại PIN. Hướng sửa: mã hóa cột bằng khóa chủ hoặc mã hóa ổ đĩa CSDL. *Đây là câu dễ bị hỏi nhất, đừng trả lời nhầm là "đã mã hóa hết".*
2. **RSA-1024 đã yếu theo chuẩn hiện nay.** Chọn vì chữ ký 128 byte vừa một APDU ngắn. Hệ thống thật nên dùng RSA-2048 hoặc ECDSA P-256.
3. **Mặc định chạy HTTP**, phù hợp demo trên một máy. Triển khai thật phải bật HTTPS, vì token nằm trong header.
4. **Mật khẩu demo mặc định** (`admin123`...) nếu không đặt biến môi trường. Backend có in cảnh báo khi khởi động.
5. **Bộ đếm đăng nhập sai nằm trong RAM**: khởi động lại thì mất, chạy nhiều máy chủ thì không dùng chung. Hướng sửa: đưa vào CSDL hoặc Redis.
6. **Bảng do Hibernate tự cập nhật** (`ddl-auto=update`). Hệ thống thật nên dùng Flyway để kiểm soát từng lần đổi cấu trúc.
7. **Mỗi bản ghi mới phải đối soát lại toàn bộ lịch sử thẻ**, khoảng 100 ms khi thẻ có 3.000 giao dịch. Hướng sửa: lưu mốc đã đối soát.
8. **Ít khóa ngoại trong CSDL.** Ví dụ `cards.passenger_id` chỉ là mã số, việc hành khách có tồn tại hay không do Service kiểm tra.
9. **Đầu đọc giả khai trạm xuống sớm hơn** với đúng giá của trạm đó thì Backend không phát hiện được, vì bản ghi hợp lệ về mọi mặt.

Các giới hạn khác ghi ở mục "Giới hạn đã biết" trong [API.md](API.md).

---

## 10. Tra nhanh trước giờ trả lời

### Con số

| Con số | Ý nghĩa |
|---|---|
| 12 giờ | Hạn token đăng nhập |
| 5 lần / 5 phút | Sai mật khẩu thì khóa tên đăng nhập |
| 2 phút, một lần | Hạn chuỗi thử thách (16 byte) |
| 10 phút | Phiên chủ thẻ |
| 15 phút, 1 giờ, 24 giờ | Ba bậc chờ khi khóa PIN |
| 1.000 – 5.000.000 đ | Số tiền mỗi lần nạp |
| 30 ngày | Vé tháng cộng thêm mỗi lần mua |
| 280.000 đ | Vé tháng liên tuyến |
| 40 + 128 byte | Bản ghi giao dịch + chữ ký |
| 30 ngày trước, 24 giờ sau | Khoảng xét phiên bản giá khi đối soát |
| 72 giờ | Thiếu bộ đếm quá lâu thì cảnh báo |
| 1 MB | Giới hạn thân yêu cầu |

### Mã HTTP

| Mã | Khi nào |
|---|---|
| 400 | Dữ liệu sai định dạng hoặc sai quy tắc |
| 401 | Chưa đăng nhập, token hết hạn |
| 403 | Sai vai trò, thiếu phiên chủ thẻ, chữ ký thẻ sai |
| 404 | Không tìm thấy |
| 409 | Xung đột: trùng mã, sai trạng thái, trùng bộ đếm |
| 413 | Dữ liệu gửi lên quá lớn |
| 422 | Thẻ không chứng minh được (thử thách hoặc chữ ký sai) |
| 429 | Đăng nhập sai quá nhiều |

### Cô hỏi "nằm ở đâu" thì mở

Trong VS Code bấm `Ctrl+P` rồi gõ tên tệp.

| Chủ đề | Tệp | Hàm |
|---|---|---|
| Đối soát giao dịch | `TransactionService` | `recordTransaction`, `accept`, `judgeFare` |
| Ký lệnh cho thẻ | `IssuerService` | `signCommand`, `authorize` |
| Phiếu nạp tiền | `TopUpVoucherService` | `redeem` |
| Phiên chủ thẻ, báo gian lận | `CardAuthService` | `openHolderSession`, `fraudReport` |
| Khóa, báo mất, cấp lại thẻ | `CardService` | `lock`, `reportLost`, `reissue` |
| Khóa PIN theo thời gian | `PinLockPolicy` | `locked`, `requireWaited` |
| Tính giá vé | `FareService` | `rideFare`, `quoteMonthlyPass` |
| Ghép chuyến đi | `TripService` | `rebuild` |
| Đăng nhập | `AuthService` | `login`, `authenticate` |
| Phân quyền | `SecurityConfig` | `securityFilterChain` |
| Mã hóa khóa riêng | `KeyVault` | `seal`, `open` |
| Nhật ký | `AuditService` | `audited` |
| Báo cáo | `ReportService` | `ridership`, `revenue`, `summary` |

---

## 11. Tự kiểm tra

Che phần trả lời, nói thành tiếng. Câu nào ấp úng thì đọc lại mục ghi trong ngoặc.

1. Nói 1 phút về Backend, có câu "không tin số liệu máy tự khai". (mục 1)
2. Một yêu cầu đi qua những lớp nào trước khi tới Service? (mục 2)
3. `state` và `adminStatus` khác nhau thế nào, vì sao cần cả hai? (mục 3)
4. Vẽ lại luồng nạp tiền, chỉ ra hai chữ ký và ai ký. (mục 4, luồng 4)
5. Bộ đếm 3 đến trước bộ đếm 2 thì Backend làm gì? (mục 4, luồng 5)
6. Gửi lại y hệt và gửi cùng bộ đếm khác nội dung khác nhau thế nào? (mục 4, luồng 5)
7. Kể 3 cờ làm thẻ vào danh sách đen và 2 cờ chỉ để cảnh báo. (mục 5)
8. Sinh viên đi tuyến 86 hai trạm hết bao nhiêu, tính ra giấy. (mục 5)
9. Vì sao phải khóa dòng thẻ? Không khóa thì sai chỗ nào? (mục 6)
10. Vì sao không dùng JWT? (mục 7)
11. Dữ liệu hành khách được mã hóa ở đâu và chưa mã hóa ở đâu? (mục 9)

**Gợi ý câu 9:** hai bản ghi của cùng thẻ tới cùng lúc, cả hai cùng đọc "bộ đếm cuối là 5". Bản ghi 7 ghi số dư trước, bản ghi 6 ghi đè sau, và số dư cuối cùng thành số cũ.

**Nếu cô hỏi điều không biết:** đừng đoán. Nói *"Phần này em chưa nắm chắc, em xin mở mã nguồn kiểm tra"*, rồi dùng bảng "Cô hỏi nằm ở đâu" ở mục 10.

---

Đọc thêm: [BACKEND.md](BACKEND.md) (mô tả kỹ thuật đầy đủ), [API.md](API.md) (hợp đồng REST), [TRA-LOI-YEU-CAU-TOI-THIEU.md](TRA-LOI-YEU-CAU-TOI-THIEU.md) (giao diện, PIN, applet).
