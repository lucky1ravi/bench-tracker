package com.wissen.product.acceptance;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The app set up to call the made-up Room Booking with the key of the agreement. */
public abstract class RoomsLinked extends RoomsStandIn {

    @DynamicPropertySource
    static void roomBookingIsSet(DynamicPropertyRegistry settings) {
        link(settings, "localhost", KEY);
    }
}
