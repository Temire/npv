package org.pario.npv.service;

/*
 * Created by Temire - 24/06/2024 (21:19)
 */

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.model.Coordinates;
import org.pario.npv.model.GeomDatum;
import org.pario.npv.model.SideData;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class CoordinatesService {

//    private   Coordinates convertNTMToGeographic(double easting, double northing, int belt) {
//        // Constants for NTM conversion
//        double a = 6378249.145; // Semimajor axis for Clarke 1880 (RGS)
//        double b = 6356514.86955; // Semiminor axis
//        double eSquared = (a * a - b * b) / (a * a); // First eccentricity squared
//        double k0 = 0.99975; // Scale factor for NTM
//        double eastingOffset = switch (belt) {
//            case 1 -> 230738.266; // West belt
//            case 2 -> 670553.984; // Mid belt
//            case 3 -> 1110369.702;
//            default -> 0; // Varies per belt
//
//            // East belt
//        };
//
//        easting -= eastingOffset;
//
//        // Conversion formulas
//        double M = northing / k0;
//        double mu = M / (a * (1 - eSquared / 4 - 3 * eSquared * eSquared / 64 - 5 * eSquared * eSquared * eSquared / 256));
//        double e1 = (1 - Math.sqrt(1 - eSquared)) / (1 + Math.sqrt(1 - eSquared));
//
//        double phi1Rad = mu + (3 * e1 / 2 - 27 * e1 * e1 * e1 / 32) * Math.sin(2 * mu)
//                + (21 * e1 * e1 / 16 - 55 * e1 * e1 * e1 * e1 / 32) * Math.sin(4 * mu)
//                + (151 * e1 * e1 * e1 / 96) * Math.sin(6 * mu);
//
//        double N1 = a / Math.sqrt(1 - eSquared * Math.sin(phi1Rad) * Math.sin(phi1Rad));
//        double T1 = Math.tan(phi1Rad) * Math.tan(phi1Rad);
//        double C1 = eSquared * Math.cos(phi1Rad) * Math.cos(phi1Rad) / (1 - eSquared);
//        double R1 = a * (1 - eSquared) / Math.pow(1 - eSquared * Math.sin(phi1Rad) * Math.sin(phi1Rad), 1.5);
//        double D = easting / (N1 * k0);
//
//        double latitude = phi1Rad - (N1 * Math.tan(phi1Rad) / R1) * (D * D / 2 - (5 + 3 * T1 + 10 * C1 - 4 * C1 * C1 - 9 * eSquared) * D * D * D * D / 24
//                + (61 + 90 * T1 + 298 * C1 + 45 * T1 * T1 - 252 * eSquared - 3 * C1 * C1) * D * D * D * D * D * D / 720);
//        double longitude = (D - (1 + 2 * T1 + C1) * D * D * D / 6 + (5 - 2 * C1 + 28 * T1 - 3 * C1 * C1 + 8 * eSquared + 24 * T1 * T1) * D * D * D * D * D / 120) / Math.cos(phi1Rad);
//
//        // Convert to degrees
//        latitude = Math.toDegrees(latitude);
//        longitude = Math.toDegrees(longitude) + getCentralMeridian(belt);
//
//        return new Coordinates(longitude, latitude);
//    }

    private Coordinates convertUTMToGeographic(double easting, double northing, int zone) {
        // Constants for UTM conversion
        double a = 6378137.0; // Semimajor axis for WGS84
        double e = 0.0818191908; // First eccentricity for WGS84
        double k0 = 0.9996; // Scale factor for UTM

        easting -= 500000.0; // Remove 500,000 meter offset for longitude
        double M = northing / k0;
        double mu = M / (a * (1 - Math.pow(e, 2) / 4 - 3 * Math.pow(e, 4) / 64 - 5 * Math.pow(e, 6) / 256));

        double e1 = (1 - Math.sqrt(1 - e * e)) / (1 + Math.sqrt(1 - e * e));

        double phi1Rad = mu + (3 * e1 / 2 - 27 * e1 * e1 * e1 / 32) * Math.sin(2 * mu)
                + (21 * e1 * e1 / 16 - 55 * e1 * e1 * e1 * e1 / 32) * Math.sin(4 * mu)
                + (151 * e1 * e1 * e1 / 96) * Math.sin(6 * mu);

        double N1 = a / Math.sqrt(1 - e * e * Math.sin(phi1Rad) * Math.sin(phi1Rad));
        double T1 = Math.tan(phi1Rad) * Math.tan(phi1Rad);
        double C1 = e * e * Math.cos(phi1Rad) * Math.cos(phi1Rad) / (1 - e * e);
        double R1 = a * (1 - e * e) / Math.pow(1 - e * e * Math.sin(phi1Rad) * Math.sin(phi1Rad), 1.5);
        double D = easting / (N1 * k0);

        double latitude = phi1Rad - (N1 * Math.tan(phi1Rad) / R1) * (D * D / 2 - (5 + 3 * T1 + 10 * C1 - 4 * C1 * C1 - 9 * e * e) * D * D * D * D / 24
                + (61 + 90 * T1 + 298 * C1 + 45 * T1 * T1 - 252 * e * e - 3 * C1 * C1) * D * D * D * D * D * D / 720);
        double longitude = (D - (1 + 2 * T1 + C1) * D * D * D / 6 + (5 - 2 * C1 + 28 * T1 - 3 * C1 * C1 + 8 * e * e + 24 * T1 * T1) * D * D * D * D * D / 120) / Math.cos(phi1Rad);

        // Convert to degrees
        latitude = Math.toDegrees(latitude);
        longitude = Math.toDegrees(longitude) + getCentralMeridian(zone);

        return new Coordinates(longitude, latitude);
    }

//    public List<Coordinates> convertNTMPolygon(double referenceEasting, double referenceNorthing, int belt, List<SideData> sides) {
//        List<Coordinates> coordinates = new ArrayList<>();
//        double currentEasting = referenceEasting;
//        double currentNorthing = referenceNorthing;
//
//        for (SideData side : sides) {
//            double distance = side.getDistance();
//
//            double angleInDegrees = convertToDecimalDegrees(side.getAngle(), side.getBearing());
//            currentEasting += distance * Math.cos(Math.toRadians(angleInDegrees));
//            currentNorthing += distance * Math.sin(Math.toRadians(angleInDegrees));
//
//            var coordinate = convertNTMToGeographic(currentEasting, currentNorthing, belt);
//            coordinates.add(coordinate);
//        }
//        return coordinates;
//    }

    public List<Coordinates> convertUTMPolygon(double referenceEasting, double referenceNorthing, int zone, List<SideData> sides, long documentId) {
        List<Coordinates> coordinates = new ArrayList<>();
        double currentEasting = referenceEasting;
        double currentNorthing = referenceNorthing;

        for (SideData side : sides) {
            double distance = side.getDistance();

            double angleInDegrees = convertToDecimalDegrees(side.getAngle(), side.getBearing());
            currentEasting += distance * Math.cos(Math.toRadians(angleInDegrees));
            currentNorthing += distance * Math.sin(Math.toRadians(angleInDegrees));

            var coordinate = convertUTMToGeographic(currentEasting, currentNorthing, zone);
            coordinate.setDocumentId(documentId);
            coordinates.add(coordinate);
        }
        return coordinates;
    }

    private double convertToDecimalDegrees(int degrees, int minutes) {
        return degrees + (minutes / 60.0);
    }

    private long convertAngleToMinutes(int angleInDegrees, int bearing) {
        return angleInDegrees * 60L + bearing;
    }

    private static double getCentralMeridian(int zoneOrBelt) {
            return (zoneOrBelt - 1) * 6 - 180 + 3;
    }

    public static Coordinates centroid(List<Coordinates> points) {
        double avgLon = points.stream().mapToDouble(Coordinates::getLongitude).average().orElse(0);
        double avgLat = points.stream().mapToDouble(Coordinates::getLatitude).average().orElse(0);
        return new Coordinates(avgLon, avgLat);
    }

    public static List<Coordinates> sortClockwise(List<Coordinates> points) {
        Coordinates center = centroid(points);

        return points.stream()
                .sorted(Comparator.comparingDouble(p ->
                        Math.atan2(
                                p.getLatitude() - center.getLatitude(),
                                p.getLongitude() - center.getLongitude()
                        )
                ))
                .toList();
    }

    public String toPolygonWkt(List<Coordinates> points) {
        if (points.size() < 3) {
            throw new IllegalArgumentException("Polygon requires at least 3 points");
        }

        points.forEach(c -> {
            if (c.getLatitude() < -90 || c.getLatitude() > 90)
                throw new IllegalArgumentException("Invalid latitude: " + c.getLatitude());
            if (c.getLongitude() < -180 || c.getLongitude() > 180)
                throw new IllegalArgumentException("Invalid longitude: " + c.getLongitude());
        });

        List<Coordinates> ordered = sortClockwise(points);

        StringBuilder wkt = new StringBuilder("POLYGON((");

        for (Coordinates c : ordered) {
            wkt.append(c.getLongitude())
                    .append(" ")
                    .append(c.getLatitude())
                    .append(", ");
        }

        Coordinates first = ordered.get(0);
        wkt.append(first.getLongitude())
                .append(" ")
                .append(first.getLatitude())
                .append("))");

        log.info("POLYGON: {}", wkt.toString());

        return wkt.toString();
    }

    private static void validate(Coordinates c) {
        if (c.getLatitude() < -90 || c.getLatitude() > 90) {
            throw new IllegalArgumentException("Invalid latitude: " + c.getLatitude());
        }
        if (c.getLongitude() < -180 || c.getLongitude() > 180) {
            throw new IllegalArgumentException("Invalid longitude: " + c.getLongitude());
        }
    }

}
