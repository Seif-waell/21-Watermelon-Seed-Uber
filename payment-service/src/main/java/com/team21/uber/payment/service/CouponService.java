package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.CouponUsageDTO;
import com.team21.uber.payment.model.Coupon;
import com.team21.uber.payment.model.DiscountType;
import com.team21.uber.payment.repository.CouponRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.team21.uber.payment.cache.CacheInvalidator;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CouponService {
    private final CouponRepository couponRepository;
    private final CacheInvalidator cacheInvalidator;

    public CouponService(CouponRepository couponRepository, CacheInvalidator cacheInvalidator) {
        this.couponRepository = couponRepository;
        this.cacheInvalidator = cacheInvalidator;
    }

    public Coupon createCoupon(Coupon coupon) { return couponRepository.save(coupon); }

    @Cacheable(value = "coupon", key = "#id")
    public Coupon getCouponById(Long id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Coupon not found"));
    }

    public List<Coupon> getAllCoupons() { return couponRepository.findAll(); }

    @Caching(evict = {
            @CacheEvict(value = "coupon", key = "#id")
    })
    public Coupon updateCoupon(Long id, Coupon updated) {
        Coupon existing = getCouponById(id);
        existing.setCode(updated.getCode());
        existing.setDiscountType(updated.getDiscountType());
        existing.setDiscountValue(updated.getDiscountValue());
        existing.setMaxUses(updated.getMaxUses());
        existing.setExpiryDate(updated.getExpiryDate());
        existing.setActive(updated.getActive());
        existing.setMetadata(updated.getMetadata());
        Coupon saved = couponRepository.save(existing);
        cacheInvalidator.evictPattern("payment-service::S5-F9::*");
        return saved;
    }

    @CacheEvict(value = "coupon", key = "#id")
    public void deleteCoupon(Long id) {
        getCouponById(id);
        couponRepository.deleteById(id);
        cacheInvalidator.evictPattern("payment-service::S5-F9::*");
    }

    @Cacheable(value = "S5-F9", key = "#limit")
    public List<CouponUsageDTO> getTopUsedCoupons(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return couponRepository.findTopUsedCoupons(pageable);
    }

}
