package com.attraction.session14_bai04.scheduler;

import com.attraction.session14_bai04.service.CartService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationReleaseScheduler {

    private final CartService cartService;

    @Scheduled(fixedDelayString = "${app.cart.release-fixed-delay-ms:60000}")
    public void releaseExpiredReservations() {
        int released = cartService.releaseExpiredReservations();
        if (released > 0) {
            log.info("Released {} expired reservations", released);
        }
    }
}

