package org.pario.npv.api.response;

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.Coordinates;

import java.util.List;

/**
 * The survey boundary of one property, together with the boundary of every other registered
 * property it intersects.
 *
 * <p>The polygons are returned to the owner and to a reviewer alike, because an overlap cannot be
 * shown on a map without them. Who owns the other parcel is answered only for a reviewer:
 * {@code propertyId}, {@code title} and {@code approvalStatus} stay null for the owner, so an
 * overlap never discloses another customer's record.
 */
@Value
@Builder
public class PropertyOverlapResponse {
    Long propertyId;
    String message;
    List<Point> propertyCoordinates;
    List<Overlap> overlaps;

    @Value
    @Builder
    public static class Overlap {
        Long propertyId;
        String title;
        String approvalStatus;
        List<Point> coordinates;
    }

    /**
     * Only what a map needs. The stored coordinate rows also carry their own identifier and the
     * document they belong to, which is of no use to a map and, for a neighbouring parcel, is
     * not the caller's record to read.
     */
    @Value
    public static class Point {
        double latitude;
        double longitude;

        public static List<Point> of(List<Coordinates> coordinates) {
            return coordinates.stream().map(c -> new Point(c.getLatitude(), c.getLongitude())).toList();
        }
    }
}
