package com.team21.uber.payment.service;

import com.team21.uber.payment.model.PaymentCoupon;
import com.team21.uber.payment.repository.PaymentCouponRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PaymentCouponService {
    private final PaymentCouponRepository repo;

    public PaymentCouponService(PaymentCouponRepository repo) { this.repo = repo; }

    public PaymentCoupon create(PaymentCoupon pc) { return repo.save(pc); }

    public PaymentCoupon getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "PaymentCoupon not found"));
    }

    public List<PaymentCoupon> getAll() { return repo.findAll(); }

    public void delete(Long id) { getById(id); repo.deleteById(id); }


}
