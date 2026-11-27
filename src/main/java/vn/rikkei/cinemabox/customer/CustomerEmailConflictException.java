package vn.rikkei.cinemabox.customer;

public class CustomerEmailConflictException extends RuntimeException {
    public CustomerEmailConflictException(String email) {
        super("Email đã được sử dụng: " + email);
    }
}
