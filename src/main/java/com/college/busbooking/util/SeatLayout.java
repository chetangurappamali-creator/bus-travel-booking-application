package com.college.busbooking.util;

import java.util.List;

public final class SeatLayout {

    private SeatLayout() { }

    public static List<Integer> adjacentSeats(int seatNumber) {
        return switch ((seatNumber - 1) % 4) {
            case 0 -> List.of(seatNumber + 1);
            case 1 -> List.of(seatNumber - 1);
            case 2 -> List.of(seatNumber + 1);
            default -> List.of(seatNumber - 1);
        };
    }
}
