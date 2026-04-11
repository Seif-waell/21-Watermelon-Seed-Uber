package com.team21.uber.driver.controller;

import com.team21.uber.driver.model.Driver;
import com.team21.uber.driver.model.DriverDocument;
import com.team21.uber.driver.repository.DriverDocumentRepository;
import com.team21.uber.driver.repository.DriverRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/documents")
public class DriverDocumentController {

    private final DriverDocumentRepository documentRepository;
    private final DriverRepository driverRepository;

    public DriverDocumentController(
            DriverDocumentRepository documentRepository,
            DriverRepository driverRepository) {
        this.documentRepository = documentRepository;
        this.driverRepository = driverRepository;
    }

    @PostMapping
    public ResponseEntity<DriverDocument> createDocument(@RequestBody DriverDocument document) {

        Long driverId = document.getDriver().getId();

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new RuntimeException("Driver not found"));

        document.setDriver(driver);

        return ResponseEntity.ok(documentRepository.save(document));
    }
}