package de.omegazirkel.risingworld.adminutils.live;

public record LivePlayerPosition(
        String uid,
        String name,
        double x,
        double y,
        double z,
        long updatedAtMs) {
}
