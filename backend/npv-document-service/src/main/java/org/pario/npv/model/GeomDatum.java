package org.pario.npv.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Getter
@Setter
@ToString
@RequiredArgsConstructor
public class GeomDatum {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long documentId;

    @Column(
            name = "geom",
            columnDefinition = "POLYGON SRID 4326",
            insertable = false,
            updatable = false
    )
    private Object geom;

}
