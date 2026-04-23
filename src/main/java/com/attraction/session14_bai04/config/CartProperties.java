package com.attraction.session14_bai04.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cart")
public class CartProperties {

    private int reservationMinutes = 15;
    private long releaseFixedDelayMs = 60000;

    public int getReservationMinutes() {
        return reservationMinutes;
    }

    public void setReservationMinutes(int reservationMinutes) {
        this.reservationMinutes = reservationMinutes;
    }

    public long getReleaseFixedDelayMs() {
        return releaseFixedDelayMs;
    }

    public void setReleaseFixedDelayMs(long releaseFixedDelayMs) {
        this.releaseFixedDelayMs = releaseFixedDelayMs;
    }
}

