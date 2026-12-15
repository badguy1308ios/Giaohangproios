# NguCanh.md — Bàn giao ngữ cảnh GiaoHangPro iOS

> Tài liệu bàn giao cho các cuộc trò chuyện ChatGPT mới. Đọc file này cùng `AGENTS.md` trước khi tiếp tục công việc.
>
> Cập nhật: 12/12/2026. Repo: `badguy1308ios/Giaohangproios`, nhánh `main`.

## 1. Nhận diện dự án

- Tên repo: `Giaohangproios`.
- Lưu ý quan trọng: tên repo có chữ **ios**, nhưng mã nguồn hiện tại là **ứng dụng Android viết bằng Kotlin/Gradle**, không phải ứng dụng iOS.
- Ứng dụng: GiaoHangPro — công cụ hỗ trợ công việc shipper Viettel Post.
- Package ứng dụng được kế thừa từ dự án cũ: `com.example.giaohangpro`.
- Công nghệ và cấu trúc: Android/Kotlin, Gradle Kotlin DSL, Android app nằm trong `app/`.
- Thiết bị người dùng thường dùng để kiểm tra: Android TECNO POVA 6.
- Nhánh làm việc chính: `main`.
- Commit mới nhất đã kiểm tra khi lập tài liệu: `80329bc9deb3dace134fee2b247477b105d30add` — “Test delivered filter requires delivered state” (12/12/2026).

## 2. Quy tắc bắt buộc khi làm việc

Đây là các ràng buộc của Hải, phải ưu tiên hơn mọi đề xuất tự tối ưu:

1. Trước mỗi lần sửa code, đọc toàn bộ `AGENTS.md` và đọc lại file nguồn mới nhất trên nhánh `main`.
2. Chỉ sửa đúng phần Hải yêu cầu. Không tự tiện đổi giao diện, nghiệp vụ, dữ liệu, kiến trúc, tên biến, tên file hoặc định dạng hàng loạt.
3. Không thêm tính năng, thư viện, điều kiện, cơ chế dự phòng hoặc code phụ nếu không cần thiết cho yêu cầu.
4. Không xóa hoặc thay đổi dữ liệu đang có ngoài phạm vi được yêu cầu.
5. Nếu phát hiện lỗi khác ngoài phạm vi, báo Hải trước; không tự sửa ké.
6. Nếu chưa xác định được nguyên nhân, nói rõ phần chưa biết và kiểm tra thêm; không đoán rồi sửa lan rộng.
7. Khi sửa logic trạng thái/đơn hàng, rà soát diff đặc biệt kỹ các dòng thay đổi trạng thái VTMan, trạng thái thanh toán, STT và dữ liệu đơn.
8. Sau khi sửa, đọc lại diff, loại bỏ thay đổi thừa, chạy kiểm thử phù hợp và build theo quy định trong `AGENTS.md`. Báo rõ kiểm thử/build nào đã chạy, kết quả ra sao và phần nào chưa kiểm chứng trên điện thoại.
9. Không tuyên bố đã sửa thành công hoặc đã kiểm tra trên thiết bị nếu chưa có bằng chứng.
10. Chỉ thay đổi tài liệu thì không cần tạo APK mới.

## 3. Quy tắc nghiệp vụ đơn hàng — tuyệt đối không tự đổi

### 3.1 Trạng thái VTMan

- Trạng thái VTMan phải được giữ nguyên theo dữ liệu thực tế.
- Nút **Giao lại** không được tự đổi TT505 thành TT500 hoặc tự ghi đè trạng thái VTMan.
- TT505 vẫn là TT505; TT515 vẫn là TT515.
- Dùng cờ giao lại cục bộ riêng để điều khiển việc đưa đơn vào tuyến, STT và thao tác giao nhận; không giả mạo trạng thái VTMan.
- Không tự ý thay đổi trạng thái đơn chỉ để thuận tiện cho bộ lọc hoặc hiển thị.

### 3.2 Đơn Bank và thao tác Giao lại — quyết định Hải đã chốt ngày 11–12/12/2026

- Đơn đã được đánh dấu **Bank** vẫn cho phép người dùng chủ động nhấn **Giao lại**.
- **Không tự động giao lại** chỉ vì đơn đang Bank.
- Không khóa, ẩn hoặc vô hiệu hóa nút **Giao lại** chỉ vì trạng thái Bank.
- Thao tác Giao lại không được tự ý xóa cờ Bank, đổi trạng thái thanh toán, hoặc thay đổi dữ liệu thanh toán.
- Sau khi người dùng chủ động chọn Giao lại, đơn Bank phải được đưa vào nhóm/tuyến giao lại phù hợp để shipper xử lý.
- Cờ `bankPending` phải tiếp tục được giữ nguyên trong luồng này.
- Không suy diễn rằng Bank đồng nghĩa với đã giao hoặc không được giao lại.

### 3.3 Bộ lọc và nhóm tuyến — trạng thái gần nhất

- Bộ lọc **Đã giao** chỉ nhận đơn khi vừa có trạng thái VTMan thuộc nhóm `TT500`, `TT506`, `TT507`, `TT508`, vừa được đánh dấu đã giao thực tế (cờ `locallyDelivered`).
- Đơn có mã trạng thái thuộc nhóm trên nhưng `locallyDelivered = false` không được lọc vào Đã giao; vẫn phải ở Chưa giao nếu không thuộc trường hợp chờ giao lại.
- Bộ lọc **Chưa giao** loại đơn đã giao thực tế và đơn đang chờ giao lại theo logic hiện hành.
- Nhóm tuyến phải bao gồm đơn Bank sau khi người dùng chủ động Giao lại; không được làm mất cờ Bank hoặc đánh dấu đơn là đã giao.
- Những quy tắc trên được phản ánh trong các thay đổi và unit test mới nhất, nhưng không đồng nghĩa đã kiểm thử toàn bộ trên điện thoại.

## 4. Tình trạng repo và thay đổi gần nhất

### 4.1 Các commit gần nhất đã xác nhận

- `80329bc9` — thêm test xác nhận bộ lọc Đã giao cần cả mã trạng thái hợp lệ và cờ đã giao thực tế.
- `c9eb1983` — sửa `OrderFilter.DELIVERED`: yêu cầu `isOrderDelivered(order)` đồng thời mã trạng thái thuộc `TT500/TT506/TT507/TT508`.
- `45751ab2` — cập nhật test nhóm tuyến: đơn Bank sau Giao lại thủ công phải xuất hiện trong nhóm tuyến, vẫn giữ `bankPending = true`, `locallyDelivered = false`.
- `8009248a` — cập nhật test bảo toàn Bank khi Giao lại thủ công và khi nhập/đồng bộ lại trạng thái VTMan.

Các commit trên là bằng chứng về thay đổi source/test; không được suy ra rằng APK đã được cài và kiểm thử trên thiết bị nếu chưa kiểm tra workflow/artifact và thiết bị tương ứng.

### 4.2 Build và ký APK

- Repo có workflow Android tại `.github/workflows/android.yml`.
- Theo thông tin bàn giao trước đây, workflow chạy unit test và build debug APK.
- Repo có keystore debug được lưu trong `app/keystore/`; cấu hình ký được dùng để giữ khả năng cài đè giữa các APK cùng package và cùng khóa ký.
- Không đưa nội dung keystore, mật khẩu, key hoặc token vào tài liệu, commit, log hay tin nhắn.
- Không tự đổi package ID hoặc signing key vì có thể làm mất khả năng cài đè bản đang dùng.
- Khi cần xác nhận build mới nhất, kiểm tra đúng workflow run gắn với commit mới nhất; không dựa vào kết quả build cũ.

## 5. Tính năng và khu vực nghiệp vụ quan trọng

Đây là phạm vi dự án đã được Hải trao đổi qua các giai đoạn. Trước khi sửa một phần cụ thể, phải kiểm tra source hiện tại để biết chính xác tính năng đã triển khai đến đâu.

### 5.1 Đơn hàng

Thông tin đơn gồm mã vận đơn (MVĐ), COD, trạng thái (TT), shop, hàng hóa, dịch vụ và thông tin người nhận.

Các dịch vụ cần hiển thị nổi bật:
- GGDH
- GG1P
- PTTX
- GBP

Yêu cầu hiển thị đã chốt: các dịch vụ trên dùng nền đỏ, chữ trắng; không tự thêm popup cảnh báo nếu Hải không yêu cầu.

### 5.2 Giao lại

- Đơn đã giao: khi Giao lại, khôi phục STT/vị trí trước khi đánh dấu Đã giao và hiển thị lại bong bóng trên bản đồ/danh sách.
- Đơn TT505 được đưa vào giao lại: STT bằng STT cuối + 1.
- Đơn Bank: áp dụng các quy tắc riêng tại mục 3.2; thao tác phải do người dùng chủ động.
- Không được làm thay đổi trạng thái VTMan hoặc dữ liệu thanh toán ngoài yêu cầu.

### 5.3 Bản đồ, GPS và STT

- Bản đồ dùng dữ liệu tọa độ khách hàng và marker đơn hàng; marker cần đồng bộ đúng với danh sách.
- Khi sửa STT, thao tác chỉnh sửa thực hiện ở danh sách trong tab Bản đồ sau khi chạm marker; không sửa trực tiếp trên marker.
- Marker được chọn cần nổi lên trên cùng, đổi màu xanh và không bị marker khác che STT.
- Nhiều đơn trùng tọa độ cần được xử lý hiển thị chồng/offset nhưng không làm sai tọa độ thực.
- Cần tránh lag khi sửa STT trên bản đồ.
- Đã từng có lỗi tọa độ khách hàng tự đổi thành dãy số khác, tọa độ ở chi tiết khác bản đồ; đây là lỗi dữ liệu nghiêm trọng, không được chỉnh tọa độ hàng loạt hoặc tự suy đoán cách sửa.
- Có tài liệu kỹ thuật liên quan: `docs/customer-coordinate-safety.md`, `docs/map-gps-extraction.md`, `docs/customer-map-identity-fix.md`.

### 5.4 Khách hàng

Thông tin khách hàng gồm tên, số điện thoại, địa chỉ, ảnh cổng nhà, tọa độ và Tên đường.

- Tên đường có gợi ý, cho phép tạo mới và quản lý trong Cài đặt → Vận hành → Quản lý Tên đường.
- Có lọc theo Tên đường và tìm số điện thoại với nhiều định dạng.
- Ảnh cổng nhà phải được lưu nội bộ trong dữ liệu app; khi thay ảnh mới phải dọn ảnh cũ theo đúng quy trình đã thống nhất.
- Không được làm mất ảnh hoặc tọa độ khách hàng khi sửa phần khác.
- Tài liệu liên quan nằm trong `docs/`, gồm các file về ảnh cổng, trích xuất khách hàng, đồng bộ và an toàn tọa độ.

### 5.5 Tích hợp VTMAN — Auto Export

Không dùng API VTMAN cho quy trình Auto Export đã mô tả; thao tác dựa trên giao diện VTMAN và nhận diện các khối/icon.

Hai thao tác độc lập:
1. **Lấy và lưu MVĐ**: quét danh sách “Gạch phát offline”, lưu CSV vào Download; không tự động mở VTMAN.
2. **Export dữ liệu đơn**: đọc MVĐ từ CSV/bộ nhớ và lấy shop, người nhận, địa chỉ, hàng hóa, dịch vụ, số điện thoại.

Quy tắc đã mô tả:
- Nhận dạng 5 icon trái theo thứ tự: shop, người nhận, địa chỉ, hàng hóa, dịch vụ; dịch vụ có thể không xuất hiện.
- Nút gọi nằm bên phải khối tên khách hàng.
- Lấy đúng số điện thoại từ màn hình gọi, quay lại một lần về danh sách; không back hai lần làm văng app.
- Sau phiên phải dọn số trong dialer để tránh lấy nhầm phiên tiếp theo.
- Resume dùng lại tọa độ nút gọi đã lưu.
- Kết thúc quay về VTMAN.
- Không tự mở VTMAN, không thêm toast; popup gọn, di chuyển được, có log và nút xóa log, Chạy/Tạm dừng và Bỏ qua.
- Không thay đổi luồng đang chạy tốt khi sửa một lỗi đơn lẻ.
- Tài liệu liên quan: `docs/vtman-icon-export.md`, `docs/vtman-success-shop-fix.md`, `docs/vtman-in-app-phone-picker-fix.md`, `docs/vtman-hyphenated-waybills.md`.

#### Quy tắc Auto Export / VTMAN Export bổ sung — 15/12/2026

- Shop là trường tùy chọn. Nếu icon/hàng Shop không có chữ hoặc không có dữ liệu Shop, để `shop = ""` và tiếp tục đọc các trường sau; tuyệt đối không chờ Shop hoặc treo/dừng cả MVĐ chỉ vì thiếu Shop.
- Không được dịch chuyển dữ liệu sang sai cột: Người nhận, Địa chỉ, Hàng hóa, Dịch vụ (nếu có), COD/trạng thái và SĐT vẫn phải được đọc theo đúng vị trí/nguồn tương ứng.
- Dịch vụ tiếp tục là trường tùy chọn như quy tắc cũ. SĐT vẫn được lấy qua luồng gọi hiện có.
- Các trường vẫn cần kiểm tra theo logic hiện hành: đúng MVĐ, nội dung ổn định, Người nhận, Địa chỉ, Hàng hóa, Trạng thái, COD và SĐT. Chỉ bỏ điều kiện bắt buộc Shop.
- Quy tắc áp dụng cho cả Auto Export và VTMAN Export; không thay đổi thao tác lấy/lưu danh sách MVĐ, luồng gọi/Back, trạng thái đơn hoặc dữ liệu khác.
- Ảnh tham chiếu: MVĐ `MBCAST1597713414`, TT500, người nhận Nguyễn Đức Đạt, COD 65.000đ; hàng Shop trống nhưng các trường sau vẫn hiển thị.

### 5.6 Đồng bộ và sao lưu khách hàng

- Định hướng đã thống nhất: đồng bộ thay đổi thay vì luôn xuất toàn bộ.
- Có sao lưu JSON cục bộ; dữ liệu quan trọng gồm thông tin khách hàng, ảnh cổng và tọa độ.
- Cài đè/hạ version cần giữ dữ liệu.
- Không tự thay đổi định dạng backup, quy trình restore hoặc xóa dữ liệu cũ khi chưa được Hải yêu cầu.
- Tài liệu liên quan: `docs/partial-customer-sync.md`.

### 5.7 Dialer và Zalo

- Nhánh Dialer từng được tách riêng để thử nghiệm ứng dụng gọi mặc định, danh bạ và lịch sử; trước khi đụng tới cần kiểm tra source hiện tại và xác định tính năng nào đã được gộp.
- Ý tưởng Zalo: lưu định danh shortcut/intent cuộc trò chuyện theo từng khách hàng để mở đúng chat kể cả khi số Zalo khác số giao hàng. Đây là yêu cầu/ý tưởng đã trao đổi; không được mặc định rằng đã tích hợp hoàn chỉnh.

## 6. Kiến trúc và kế hoạch refactor

Kế hoạch refactor đã thống nhất theo từng bước, không làm đồng loạt:

1. Tách Map/GPS khỏi `MainActivity.kt`.
2. Sau khi bước 1 ổn định và được kiểm tra, tách Orders/Customers/ViewModel.
3. Hoãn việc dọn nhóm tools/scripts và dependencies cho đến khi có yêu cầu riêng.

Không được biến kế hoạch refactor thành lý do để tự ý viết lại kiến trúc trong một yêu cầu sửa lỗi nhỏ. Mỗi bước phải có phạm vi rõ ràng, kiểm thử phù hợp và giữ nguyên hành vi cũ.

## 7. Tài liệu hiện có trong repo

- `AGENTS.md`: quy tắc bắt buộc khi sửa code — phải đọc trước mỗi lần làm việc.
- `MIGRATION.md`: lịch sử chuyển repo từ dự án cũ.
- `README.md`: ghi chú bản đồ OSM/Goong và cấu hình liên quan.
- `docs/`: tài liệu kỹ thuật theo từng phần như bản đồ/GPS, khách hàng, tọa độ, ảnh cổng, đồng bộ và VTMAN.

Không thay thế hoặc xóa các tài liệu chuyên đề này bằng NguCanh.md. File này chỉ là trang tổng hợp để khôi phục bối cảnh nhanh.

## 8. Cách bắt đầu ở cuộc trò chuyện mới

Khi mở cuộc trò chuyện mới, Hải có thể gửi link repo và nói:

> Mây đọc `NguCanh.md` và `AGENTS.md` trong repo badguy1308ios/Giaohangproios, kiểm tra trạng thái source/commit mới nhất rồi tiếp tục đúng công việc đang làm. Không sửa code trước khi xác định yêu cầu và đọc các file liên quan.

Trợ lý ở cuộc trò chuyện mới cần:
1. Đọc file này và toàn bộ `AGENTS.md`.
2. Kiểm tra commit mới nhất trên `main`, không mặc định nội dung trong tài liệu vẫn là trạng thái mới nhất.
3. Kiểm tra workflow/build/test khi cần.
4. Đọc source thực tế liên quan đến yêu cầu hiện tại.
5. Phân biệt rõ: yêu cầu đã chốt, code đã có, unit test đã chạy, build đã thành công và đã kiểm tra trên điện thoại — đây là năm mức xác nhận khác nhau.

## 9. Việc đang ở trạng thái gần nhất tại thời điểm lập file

- Các commit ngày 12/12/2026 vừa cập nhật điều kiện bộ lọc Đã giao và unit test tương ứng.
- Quy tắc đơn Bank được Giao lại thủ công đã được phản ánh trong test nhóm tuyến: đơn được đưa vào nhóm tuyến nhưng vẫn giữ Bank và chưa đánh dấu giao thực tế.
- Chưa có bằng chứng trong lần lập tài liệu này về việc cài APK commit mới nhất và kiểm tra trực tiếp trên TECNO POVA 6.
- Việc tiếp theo phải dựa trên yêu cầu mới của Hải; không tự chọn thêm tính năng để làm.

---

**Nguyên tắc quan trọng nhất:** giữ nguyên nghiệp vụ và những phần app đang chạy ổn định. Chỉ làm đúng yêu cầu của Hải, kiểm chứng trung thực và ghi lại kết quả để cuộc trò chuyện sau tiếp tục được.
