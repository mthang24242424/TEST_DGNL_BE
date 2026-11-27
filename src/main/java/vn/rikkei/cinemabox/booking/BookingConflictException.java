package vn.rikkei.cinemabox.booking;

public class BookingConflictException extends RuntimeException {
    private final String error;

    public BookingConflictException(String error, String message) {
        super(message);
        this.error = error;
    }

    public String getError() {
        return error;
    }
}
