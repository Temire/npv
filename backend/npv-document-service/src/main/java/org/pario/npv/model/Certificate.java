package org.pario.npv.model;


import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/*
 * Created by Temire - 28/08/2024 (20:04)
 */
@Entity
@Table(name = "certificate_of_submission")
@Getter
@Setter
@ToString
@RequiredArgsConstructor
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private long userId;
    private long propertyId;
    private LocalDateTime registeredDate;

    private String owner, certificateNo, registeredBy, location;

    /**
     * Id of the stamp key this certificate's code was derived with, so it can
     * still be verified after that key has been replaced for new issuance. Null
     * on certificates issued before stamp keys were versioned; those are verified
     * under the legacy key id. See CertificateStampKeys.
     */
    @Column(name = "stamp_key_id", length = 64)
    private String stampKeyId;
}
