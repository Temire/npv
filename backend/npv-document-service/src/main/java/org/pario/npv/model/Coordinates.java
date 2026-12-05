package org.pario.npv.model;

import jakarta.persistence.*;
import lombok.*;

/*
 * Created by Temire - 24/06/2024 (21:17)
 */
@Entity
@Getter
@Setter
@ToString
@RequiredArgsConstructor
public class Coordinates {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Long id;

    private long documentId;
    private double longitude;
    private double latitude;

    public Coordinates(double longitude, double latitude) {
        this.longitude = longitude;
        this.latitude = latitude;
    }
}
