package com.student.electricity.backend.controllers;

import com.student.electricity.backend.database.CustomerEntity;
import com.student.electricity.backend.repositories.BackendRepositories.CustomerRepo;
import com.student.electricity.shared.validation.ValidationUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Year;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerRepo customerRepo;

    public CustomerController(CustomerRepo customerRepo) {
        this.customerRepo = customerRepo;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public List<CustomerEntity> list(@RequestParam(required = false) String q) {
        if (q == null || q.isBlank()) {
            return customerRepo.findAll();
        }
        return customerRepo.findByFullNameContainingIgnoreCaseOrConsumerIdContainingIgnoreCaseOrCityContainingIgnoreCase(q, q, q);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public CustomerEntity create(@RequestBody CustomerEntity customer) {
        ValidationUtils.requireNonBlank(customer.getFullName(), "Full name");
        ValidationUtils.validateMobile(customer.getMobile());
        ValidationUtils.validateEmail(customer.getEmail());
        ValidationUtils.requireNonBlank(customer.getAddress(), "Address");
        ValidationUtils.requireNonBlank(customer.getCity(), "City");
        ValidationUtils.requireNonBlank(customer.getState(), "State");
        ValidationUtils.validatePinCode(customer.getPinCode());
        if (customer.getConsumerId() == null || customer.getConsumerId().isBlank()) {
            customer.setConsumerId(String.format("EB-%d-%04d", Year.now().getValue(), customerRepo.count() + 1));
        }
        customer.setUpdatedAt(System.currentTimeMillis());
        return customerRepo.save(customer);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public CustomerEntity update(@PathVariable Long id, @RequestBody CustomerEntity body) {
        CustomerEntity existing = customerRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found."));
        ValidationUtils.requireNonBlank(body.getFullName(), "Full name");
        ValidationUtils.validateMobile(body.getMobile());
        ValidationUtils.validatePinCode(body.getPinCode());
        existing.setFullName(body.getFullName().trim());
        existing.setMobile(body.getMobile().trim());
        existing.setEmail(body.getEmail());
        existing.setAddress(body.getAddress().trim());
        existing.setCity(body.getCity().trim());
        existing.setState(body.getState().trim());
        existing.setPinCode(body.getPinCode().trim());
        existing.setConnectionType(body.getConnectionType());
        existing.setUpdatedAt(System.currentTimeMillis());
        return customerRepo.save(existing);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        customerRepo.deleteById(id);
    }
}
