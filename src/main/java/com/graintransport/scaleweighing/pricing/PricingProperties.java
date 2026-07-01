package com.graintransport.scaleweighing.pricing;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "scale-weighing.pricing")
public class PricingProperties {

    private BigDecimal minMargin = BigDecimal.valueOf(0.05);
    private BigDecimal maxMargin = BigDecimal.valueOf(0.20);

    /**
     * Reference capacity (tons) used to auto-create a branch+grain-type stock record
     * the first time a weighing is persisted for a combination with no prior stock
     * cadastro. Must be a value representative of real dock/silo capacity, not the
     * size of a single truckload — otherwise the first delivery would make the branch
     * look "full" (occupancy 100%) and collapse the margin to the minimum, even though
     * the grain was scarce (stock was zero) right before that truck arrived. Branches
     * should register the real capacity via `PUT /api/v1/grain-stocks/{id}` as soon as
     * possible; this default is only a stopgap for the very first delivery.
     */
    private BigDecimal defaultReferenceCapacityTons = BigDecimal.valueOf(500);

    public BigDecimal getMinMargin() {
        return minMargin;
    }

    public void setMinMargin(BigDecimal minMargin) {
        this.minMargin = minMargin;
    }

    public BigDecimal getMaxMargin() {
        return maxMargin;
    }

    public void setMaxMargin(BigDecimal maxMargin) {
        this.maxMargin = maxMargin;
    }

    public BigDecimal getDefaultReferenceCapacityTons() {
        return defaultReferenceCapacityTons;
    }

    public void setDefaultReferenceCapacityTons(BigDecimal defaultReferenceCapacityTons) {
        this.defaultReferenceCapacityTons = defaultReferenceCapacityTons;
    }
}
