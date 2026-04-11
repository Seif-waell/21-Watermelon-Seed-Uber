package com.team21.uber.payment.dto;

import com.team21.uber.payment.model.DiscountType;

import java.time.LocalDateTime;

public class CouponUsageDTO {
    private Long couponId;
    private String code;
    private DiscountType discountType;
    private Double discountValue;
    private Integer timesUsed;
    private Double totalDiscountGiven;
    private Boolean active;
    private Boolean expired;

    public CouponUsageDTO(Long couponId, String code, DiscountType discountType,
                          Double discountValue, Integer timesUsed,
                          Double totalDiscountGiven, Boolean active,
                          LocalDateTime expiryDate) {
        this.couponId = couponId;
        this.code = code;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.timesUsed = timesUsed;
        this.totalDiscountGiven = totalDiscountGiven;
        this.active = active;
        this.expired = expiryDate != null && expiryDate.isBefore(LocalDateTime.now());
    }

    public Long getCouponId() { return couponId; }
    public String getCode() { return code; }
    public DiscountType getDiscountType() { return discountType; }
    public Double getDiscountValue() { return discountValue; }
    public Integer getTimesUsed() { return timesUsed; }
    public Double getTotalDiscountGiven() { return totalDiscountGiven; }
    public Boolean getActive() { return active; }
    public Boolean getExpired() { return expired; }
}
