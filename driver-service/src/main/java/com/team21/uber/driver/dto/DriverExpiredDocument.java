package com.team21.uber.driver.dto;

import com.team21.uber.driver.model.DocumentType;
import com.team21.uber.driver.model.DriverStatus;
import java.util.List;

public class DriverExpiredDocument {
 
    private Long driverId;
    private String driverName;
    private DriverStatus status;
    private List<DocumentType> expiredDocumentTypes;
 
    private DriverExpiredDocument() {}
 
    // Keep the original constructor so existing call sites compile without changes
    public DriverExpiredDocument(Long driverId, String name, DriverStatus status,
                                  List<DocumentType> expiredDocumentTypes) {
        this.driverId = driverId;
        this.driverName = name;
        this.status = status;
        this.expiredDocumentTypes = expiredDocumentTypes;
    }
 
    public Long getDriverId()                          { return driverId; }
    public String getDriverName()                      { return driverName;}
    public DriverStatus getStatus()                    { return status; }
    public List<DocumentType> getExpiredDocumentTypes(){ return expiredDocumentTypes; }
 
    public static Builder builder() {
        return new Builder();
    }
 
    public static class Builder {
        private final DriverExpiredDocument dto = new DriverExpiredDocument();
 
        public Builder driverId(Long driverId) {
            dto.driverId = driverId;
            return this;
        }
 
        public Builder name(String name) {
            dto.driverName = name;
            return this;
        }
 
        public Builder status(DriverStatus status) {
            dto.status = status;
            return this;
        }
 
        public Builder expiredDocumentTypes(List<DocumentType> expiredDocumentTypes) {
            dto.expiredDocumentTypes = expiredDocumentTypes;
            return this;
        }
 
        public DriverExpiredDocument build() {
            return dto;
        }
    }
}

