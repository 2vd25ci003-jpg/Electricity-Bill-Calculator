package com.student.electricity.services;

import com.student.electricity.models.MeterReading;
import com.student.electricity.repositories.MeterReadingRepository;
import com.student.electricity.utils.ValidationUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class MeterReadingService {
    private final MeterReadingRepository repository;

    public MeterReadingService(MeterReadingRepository repository) {
        this.repository = repository;
    }

    public MeterReading recordReading(MeterReading reading) {
        if (reading == null) {
            throw new IllegalArgumentException("Meter reading cannot be null.");
        }
        if (reading.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Please select a valid customer.");
        }
        if (reading.getPreviousReading() < 0 || reading.getCurrentReading() < 0) {
            throw new IllegalArgumentException("Meter readings cannot be negative.");
        }
        if (reading.getCurrentReading() < reading.getPreviousReading()) {
            throw new IllegalArgumentException("Current meter reading cannot be less than previous reading.");
        }
        ValidationUtils.validateBillingMonth(reading.getBillingMonth());
        if (reading.getReadingDate() == null) {
            reading.setReadingDate(LocalDate.now());
        }
        if (repository.existsForCustomerAndMonth(reading.getCustomerId(), reading.getBillingMonth().trim())) {
            throw new IllegalStateException(
                    "Duplicate reading prevented: A meter reading already exists for this customer in " + reading.getBillingMonth() + ".");
        }
        reading.setUnitsConsumed(reading.getCurrentReading() - reading.getPreviousReading());
        reading.setBillingMonth(reading.getBillingMonth().trim());
        return repository.insert(reading);
    }

    public int getSuggestedPreviousReading(int customerId) {
        return repository.findLatestByCustomerId(customerId)
                .map(MeterReading::getCurrentReading)
                .orElse(0);
    }

    public Optional<MeterReading> getLatestReading(int customerId) {
        return repository.findLatestByCustomerId(customerId);
    }

    public List<MeterReading> getAllReadings() {
        return repository.findAll();
    }

    public List<MeterReading> getReadingsForCustomer(int customerId) {
        return repository.findByCustomerId(customerId);
    }

    public void deleteReading(int id) {
        repository.deleteById(id);
    }
}
