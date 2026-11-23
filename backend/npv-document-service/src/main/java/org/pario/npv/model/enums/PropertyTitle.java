package org.pario.npv.model.enums;

/*
 * Created by Temire - 06/07/2024 (12:58)
 */

public enum PropertyTitle {
    CERTIFICATE_OF_OCCUPANCY("Certificate of Occupancy"),
    DEED_OF_ASSIGNMENT("Deed of Assignment"),
    REGISTERED_CONVEYANCE("Registered Conveyance/Transfer of Title"),
    DEED_OF_SUBLEASE("Deed of Sublease"),
    GOVERNORS_CONSENT("Governor's Consent"),
    STATUTORY_RIGHT_OF_OCCUPANCY("Statutory Right of Occupancy"),
    MORTGAGE_DEED("Mortgage Deed"),
    LAND_USE_ACT_TITLE("Land Use Act Title");

    private final String title;

    PropertyTitle(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
