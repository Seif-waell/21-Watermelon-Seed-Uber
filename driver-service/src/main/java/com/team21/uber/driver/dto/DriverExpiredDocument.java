package com.team21.uber.driver.dto;

import com.team21.uber.driver.model.DocumentType;
import com.team21.uber.driver.model.DriverStatus;
import java.util.List;

public class DriverExpiredDocument {

    private Long driverId;
    private String driverName;
    private DriverStatus driverStatus;
    private List<DocumentType> expiredDocuments;
    private int expiredCount;

    public DriverExpiredDocument(Long driverId,
                                  String driverName,
                                  DriverStatus driverStatus,
                                  List<DocumentType> expiredDocuments) {
        this.driverId = driverId;
        this.driverName = driverName;
        this.driverStatus = driverStatus;
        this.expiredDocuments = expiredDocuments;
        this.expiredCount = expiredDocuments.size();
    }

    public Long getDriverId() { return driverId; }
    public String getDriverName() { return driverName; }
    public DriverStatus getDriverStatus() { return driverStatus; }
    public List<DocumentType> getExpiredDocuments() { return expiredDocuments; }
    public int getExpiredCount() { return expiredCount; }
}

