package com.constructionmgmt.rules;

/** Rules for VendorEO. */
public final class VendorRules {
    private VendorRules() { }

    public static void validate(String vendorCode, String vendorName, String email, String status) {
        new Violations()
            .requireText(vendorCode, "Vendor code")
            .requireText(vendorName, "Vendor name")
            .requireEmail(email, "Email")
            .requireOneOf(status, Statuses.VENDOR, "Vendor status")
            .throwIfAny();
    }
}
