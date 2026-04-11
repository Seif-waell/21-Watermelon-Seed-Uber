package com.team21.uber.user.controller;



import com.team21.uber.user.model.SavedAddress;
import com.team21.uber.user.repository.SavedAddressRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

        import java.util.List;

@RestController
@RequestMapping("/api/saved-addresses")
public class SavedAddressController {

    private final SavedAddressRepository savedAddressRepository;

    public SavedAddressController(SavedAddressRepository savedAddressRepository) {
        this.savedAddressRepository = savedAddressRepository;
    }

    @PostMapping
    public ResponseEntity<SavedAddress> create(@RequestBody SavedAddress savedAddress) {
        return ResponseEntity.ok(savedAddressRepository.save(savedAddress));
    }

    @GetMapping
    public ResponseEntity<List<SavedAddress>> getAll() {
        return ResponseEntity.ok(savedAddressRepository.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SavedAddress> getById(@PathVariable Long id) {
        return savedAddressRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        savedAddressRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}