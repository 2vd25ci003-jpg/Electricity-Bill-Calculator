package com.student.electricity.services;

import com.student.electricity.models.Customer;
import com.student.electricity.repositories.CustomerRepository;
import com.student.electricity.utils.ValidationUtils;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;

public class CustomerService {
    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    public String generateConsumerId() {
        int seq = repository.getNextSequenceNumber();
        return String.format("EB-%d-%04d", Year.now().getValue(), seq);
    }

    public Customer createCustomer(Customer customer) {
        validateCustomer(customer);
        if (customer.getConsumerId() == null || customer.getConsumerId().isBlank()) {
            customer.setConsumerId(generateConsumerId());
        }
        if (customer.getRegistrationDate() == null) {
            customer.setRegistrationDate(LocalDate.now());
        }
        return repository.insert(customer);
    }

    public void updateCustomer(Customer customer) {
        if (customer.getId() <= 0) {
            throw new IllegalArgumentException("Invalid customer ID for update.");
        }
        validateCustomer(customer);
        repository.update(customer);
    }

    public void deleteCustomer(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid customer ID.");
        }
        repository.deleteById(id);
    }

    public Optional<Customer> findById(int id) {
        return repository.findById(id);
    }

    public List<Customer> getAllCustomers() {
        return repository.findAll();
    }

    public List<Customer> searchCustomers(String query) {
        if (query == null || query.isBlank()) {
            return repository.findAll();
        }
        return repository.search(query);
    }

    public List<Customer> getRecentCustomers(int limit) {
        return repository.findRecent(limit);
    }

    private void validateCustomer(Customer c) {
        if (c == null) {
            throw new IllegalArgumentException("Customer cannot be null.");
        }
        ValidationUtils.requireNonBlank(c.getFullName(), "Full name");
        ValidationUtils.validateMobile(c.getMobile());
        ValidationUtils.validateEmail(c.getEmail());
        ValidationUtils.requireNonBlank(c.getAddress(), "Address");
        ValidationUtils.requireNonBlank(c.getCity(), "City");
        ValidationUtils.requireNonBlank(c.getState(), "State");
        ValidationUtils.validatePinCode(c.getPinCode());
        if (c.getConnectionType() == null) {
            throw new IllegalArgumentException("Connection type is required.");
        }
        c.setFullName(c.getFullName().trim());
        c.setMobile(c.getMobile().trim());
        c.setEmail(c.getEmail() == null ? "" : c.getEmail().trim());
        c.setAddress(c.getAddress().trim());
        c.setCity(c.getCity().trim());
        c.setState(c.getState().trim());
        c.setPinCode(c.getPinCode().trim());
    }
}
