# Bài làm CinemaBox – Database + Backend

Họ tên:Nguyễn Mạnh Thắng
Mã sinh viên:
Lớp:CNTT1

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/showtimes/{id}
- [x] F1  - [x] F2  - [ ] F3  - [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Mỗi yêu cầu đặt vé khóa dòng suất chiếu bằng `PESSIMISTIC_WRITE` trong transaction. Request sau chỉ kiểm tra ghế sau khi request đang giữ khóa commit hoặc rollback, nên không thể cùng đọc rồi bán lặp lại số ghế cuối. Test đồng thời `concurrentRequestsCannotSellMoreThanAvailableSeats` gửi 10 request vào suất có 5 ghế và kiểm tra đúng 5 request thành công, ghế còn lại bằng 0. Test đã được viết nhưng chưa chạy được trong môi trường hiện tại vì không có lệnh Maven.

### Cách bạn hoàn tác khi thanh toán lỗi

Ghế chỉ được cập nhật và vé chỉ được lưu trong cùng transaction với xử lý thanh toán. `PaymentFailedException` là unchecked exception nên Spring rollback transaction; API chuyển lỗi đó thành 402 `PAYMENT_FAILED`. Test `paymentFailureRollsBackSeatAndBookingChanges` kiểm tra số ghế và tập vé không đổi sau khi cổng từ chối; test đã viết nhưng chưa chạy được vì môi trường hiện tại không có Maven.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

- `BookingServiceTest.paymentFailureRollsBackSeatAndBookingChanges`: thanh toán vượt hạn mức bị từ chối, ghế và dữ liệu vé được giữ nguyên.
- `BookingServiceTest.concurrentRequestsCannotSellMoreThanAvailableSeats`: 10 request đồng thời cùng đặt 1 ghế khi chỉ còn 5; đúng 5 thành công và không bán vượt ghế.

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Làm API khách hàng theo 4.2.4 | Tạo DTO, service, controller, validation và phân trang | Giữ cấu trúc controller → service → repository và trả DTO; rà lại từng quy tắc trong đặc tả. |
| 2 | Hoàn thiện đặt vé an toàn theo 4.3 | Khóa pessimistic dòng suất chiếu trong transaction; để lỗi thanh toán làm rollback | Giữ khóa dòng vì nhiều request cùng suất phải tuần tự kiểm tra ghế. Thêm test đồng thời và test rollback; chưa thể chạy vì `mvn` không có trong môi trường. |
| 3 | Hoàn thiện phần nâng cao | Thêm hủy vé có khóa, ràng buộc CHECK cho số ghế không âm | Giữ hủy vé trong transaction và test trạng thái/ghế được cập nhật; chưa chạy test do thiếu Maven. |
