package com.team21.uber.payment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "rides")
public class Ride {

    @Id
    private Long id;

    @Enumerated(EnumType.STRING)
    private RideStatus status;

    public Long getId() { return id; }

    public RideStatus getStatus() { return status; }
}