package com.team21.uber.payment.service;

import com.team21.uber.payment.dto.CouponUsageDTO;
import com.team21.uber.payment.model.Coupon;
import com.team21.uber.payment.model.DiscountType;
import com.team21.uber.payment.repository.CouponRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CouponService {
    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    public Coupon createCoupon(Coupon coupon) { return couponRepository.save(coupon); }

    public Coupon getCouponById(Long id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Coupon not found"));
    }

    public List<Coupon> getAllCoupons() { return couponRepository.findAll(); }

    public Coupon updateCoupon(Long id, Coupon updated) {
        Coupon existing = getCouponById(id);
        existing.setCode(updated.getCode());
        existing.setDiscountType(updated.getDiscountType());
        existing.setDiscountValue(updated.getDiscountValue());
        existing.setMaxUses(updated.getMaxUses());
        existing.setExpiryDate(updated.getExpiryDate());
        existing.setActive(updated.getActive());
        existing.setMetadata(updated.getMetadata());
        return couponRepository.save(existing);
    }

    public void deleteCoupon(Long id) {
        getCouponById(id);
        couponRepository.deleteById(id);
    }

    public List<CouponUsageDTO> getTopUsedCoupons(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return couponRepository.findTopUsedCoupons(pageable);
    }

}
