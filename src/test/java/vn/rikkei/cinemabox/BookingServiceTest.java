package vn.rikkei.cinemabox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import vn.rikkei.cinemabox.booking.Booking;
import vn.rikkei.cinemabox.booking.BookingConflictException;
import vn.rikkei.cinemabox.booking.BookingRepository;
import vn.rikkei.cinemabox.booking.BookingService;
import vn.rikkei.cinemabox.booking.CreateBookingRequest;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@SpringBootTest
@AutoConfigureMockMvc
class BookingServiceTest {

    @Autowired private MockMvc mvc;
    @Autowired private BookingService bookingService;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private ShowtimeRepository showtimeRepository;

    @Test
    void paymentFailureRollsBackSeatAndBookingChanges() throws Exception {
        Showtime showtime = showtimeRepository.findById(6L).orElseThrow(); // 110,000 x 10 exceeds gateway limit.
        int seatsBefore = showtime.getAvailableSeats();
        Set<Long> bookingIdsBefore = bookingRepository.findAll().stream().map(Booking::getId).collect(Collectors.toSet());

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":2,\"showtimeId\":6,\"quantity\":10}"))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));

        assertEquals(seatsBefore, showtimeRepository.findById(6L).orElseThrow().getAvailableSeats());
        assertEquals(bookingIdsBefore, bookingRepository.findAll().stream().map(Booking::getId).collect(Collectors.toSet()));
    }

    @Test
    void concurrentRequestsCannotSellMoreThanAvailableSeats() throws Exception {
        Showtime showtime = showtimeRepository.findById(3L).orElseThrow();
        int originalSeats = showtime.getAvailableSeats();
        Set<Long> bookingIdsBefore = bookingRepository.findAll().stream().map(Booking::getId).collect(Collectors.toSet());
        showtime.setAvailableSeats(5);
        showtimeRepository.saveAndFlush(showtime);

        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Future<Boolean>> outcomes = new ArrayList<>();
        try {
            List<Callable<Boolean>> requests = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                requests.add(() -> {
                    try {
                        bookingService.create(new CreateBookingRequest(2L, 3L, 1));
                        return true;
                    } catch (BookingConflictException ex) {
                        if (!"NOT_ENOUGH_SEATS".equals(ex.getError())) throw ex;
                        return false;
                    }
                });
            }
            for (Callable<Boolean> request : requests) outcomes.add(pool.submit(request));

            int successful = 0;
            for (Future<Boolean> outcome : outcomes) if (outcome.get()) successful++;
            assertEquals(5, successful);
            assertEquals(0, showtimeRepository.findById(3L).orElseThrow().getAvailableSeats());
        } finally {
            pool.shutdownNow();
            bookingRepository.findAll().stream()
                    .filter(booking -> !bookingIdsBefore.contains(booking.getId()))
                    .forEach(bookingRepository::delete);
            Showtime restore = showtimeRepository.findById(3L).orElseThrow();
            restore.setAvailableSeats(originalSeats);
            showtimeRepository.saveAndFlush(restore);
        }
    }
}
