package com.chestersolution.health.api.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** A citation stored as a row in its own table (answer_citations). */
@Embeddable
public class StoredCitation {

    private String drugName;
    private String section;

    @Column(length = 4000)
    private String quote;

    private boolean verified;

    protected StoredCitation() {
    }

    public StoredCitation(String drugName, String section, String quote, boolean verified) {
        this.drugName = drugName;
        this.section = section;
        this.quote = quote;
        this.verified = verified;
    }

    public String getDrugName() { return drugName; }
    public String getSection() { return section; }
    public String getQuote() { return quote; }
    public boolean isVerified() { return verified; }
}
