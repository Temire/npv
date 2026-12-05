package org.pario.npv.model;

/*
 * Created by Temire - 14/05/2024 (13:12)
 */

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy;
import org.pario.npv.model.enums.DocumentType;

import java.util.Objects;

@Entity
@Getter
@Setter
@ToString
@RequiredArgsConstructor
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long propertyAssetId;

    @Enumerated(EnumType.STRING)
    private DocumentType documentType;

    private String documentUrl; // Path to uploaded document file or URL
}