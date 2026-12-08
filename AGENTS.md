# Quy định sửa code GiaoHangPro

Áp dụng cho toàn bộ repository. Đây là yêu cầu của Hải để bảo vệ app đang dùng thực tế.

## Bắt buộc trước mỗi lần sửa code

- Đọc lại toàn bộ file `AGENTS.md` này trước khi bắt đầu sửa code, kể cả khi tiếp tục công việc ở phiên mới.
- Xác định đúng yêu cầu hiện tại, phần code liên quan và phạm vi thay đổi tối thiểu cần thiết.

## Điều kiện thực hiện

- Không thay đổi code hoặc hành vi đang chạy tốt nằm ngoài yêu cầu của Hải.
- Không thêm code, tính năng, điều kiện kiểm tra, thư viện hoặc cơ chế dự phòng không cần thiết cho yêu cầu đang xử lý.
- Chỉ sửa phần trực tiếp liên quan đến lỗi hoặc thay đổi Hải yêu cầu. Nếu cần sửa phần dùng chung để đáp ứng yêu cầu, phải xác định ảnh hưởng và giữ nguyên hành vi của các luồng không liên quan.
- Không tiện tay dọn kiến trúc, đổi tên, định dạng lại hàng loạt hoặc tối ưu phần khác khi chưa nằm trong yêu cầu.
- Không xóa hoặc thay đổi dữ liệu đang có ngoài phạm vi Hải yêu cầu.
- Khi chưa có bằng chứng về nguyên nhân lỗi, nói rõ điều chưa xác định; không đoán rồi sửa lan rộng hoặc báo đã sửa dứt điểm.

## Không tự ý đổi nghiệp vụ hoặc dữ liệu

- Không tự ý thay đổi bất cứ hành vi, trạng thái, dữ liệu hoặc tính năng nào khi Hải chưa yêu cầu; không suy diễn yêu cầu đổi giao diện/màu nền thành quyền đổi nghiệp vụ.
- Không tự đổi trạng thái MVĐ để thuận tiện cho hiển thị hoặc đưa đơn vào tuyến. Nếu cần thay đổi ngoài yêu cầu, phải mô tả cụ thể và được Hải đồng ý trước khi thực hiện.
- Nút Giao lại phải giữ nguyên trạng thái VTMan: TT505 vẫn TT505, TT515 vẫn TT515, tuyệt đối không đổi thành TT500. Dùng dấu giao lại cục bộ riêng để điều khiển tuyến, STT và thao tác giao nhận.
- Khi rà soát diff, kiểm tra riêng mọi dòng ghi trạng thái/dữ liệu; không được đưa thêm thay đổi nghiệp vụ ngoài phạm vi đã được yêu cầu.

## Phác thảo giao diện đã được Hải chốt

- Khi Hải yêu cầu phác thảo giao diện và đã chốt bản mẫu, phải triển khai giao diện giống 100% bản Hải chốt. Bản mẫu đó là chuẩn đối chiếu cho bố cục, vị trí, kích thước, màu sắc, chữ, biểu tượng và các thành phần hiển thị.
- Không tự ý thêm, xóa, thay thế hoặc di chuyển bất kỳ thành phần nào, và không thay đổi tính năng hoặc hành vi ngoài yêu cầu.
- Nếu sau khi Hải chốt phát sinh vấn đề quan trọng buộc phải khác bản mẫu hoặc đổi phạm vi, phải dừng code phần đó, nêu rõ lý do và phương án, rồi chờ Hải chốt lại mới tiếp tục.
- Sau khi build, đối chiếu giao diện chạy thật với bản đã chốt. Nếu chưa xem được giao diện chạy thật, phải báo chưa xác nhận; không tuyên bố đã khớp 100%.

## Kiểm tra sau khi sửa

- Đọc lại diff, loại bỏ thay đổi không cần thiết và kiểm tra các luồng đang hoạt động có liên quan.
- Với thay đổi code app: chạy kiểm thử phù hợp và build; báo rõ kết quả, phần chưa kiểm chứng trên điện thoại và gửi link bản cài khi build thành công.
- Chỉ thay đổi tài liệu thì không cần tạo bản APK mới.
