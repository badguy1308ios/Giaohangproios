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

## Kiểm tra sau khi sửa

- Đọc lại diff, loại bỏ thay đổi không cần thiết và kiểm tra các luồng đang hoạt động có liên quan.
- Với thay đổi code app: chạy kiểm thử phù hợp và build; báo rõ kết quả, phần chưa kiểm chứng trên điện thoại và gửi link bản cài khi build thành công.
- Chỉ thay đổi tài liệu thì không cần tạo bản APK mới.
