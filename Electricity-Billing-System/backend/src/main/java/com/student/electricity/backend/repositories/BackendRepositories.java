package com.student.electricity.backend.repositories;

import com.student.electricity.backend.database.*;
import com.student.electricity.shared.models.ConnectionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BackendRepositories {
    interface UserRepo extends JpaRepository<AppUserEntity, Long> {
        Optional<AppUserEntity> findByUsername(String username);
    }

    interface CustomerRepo extends JpaRepository<CustomerEntity, Long> {
        Optional<CustomerEntity> findByConsumerId(String consumerId);
        List<CustomerEntity> findByFullNameContainingIgnoreCaseOrConsumerIdContainingIgnoreCaseOrCityContainingIgnoreCase(
                String name, String consumerId, String city);
    }

    interface MeterReadingRepo extends JpaRepository<MeterReadingEntity, Long> {
        boolean existsByCustomerIdAndBillingMonth(Long customerId, String billingMonth);
        List<MeterReadingEntity> findByCustomerIdOrderByBillingMonthDesc(Long customerId);
        Optional<MeterReadingEntity> findTopByCustomerIdOrderByBillingMonthDescIdDesc(Long customerId);
    }

    interface BillRepo extends JpaRepository<BillEntity, Long> {
        Optional<BillEntity> findByBillNumber(String billNumber);
        List<BillEntity> findByCustomerIdOrderByBillDateDesc(Long customerId);
        boolean existsByMeterReadingIdAndStatusNot(Long meterReadingId, com.student.electricity.shared.models.BillStatus status);

        @Query("SELECT COALESCE(SUM(b.totalPayable - b.paidAmount), 0) FROM BillEntity b WHERE b.customerId = :cid AND b.status IN ('UNPAID', 'PARTIAL')")
        double sumOutstandingForCustomer(@Param("cid") Long customerId);
    }

    interface PaymentRepo extends JpaRepository<PaymentEntity, Long> {
        List<PaymentEntity> findByCustomerIdOrderByPaymentDateDesc(Long customerId);
        List<PaymentEntity> findByBillIdOrderByPaymentDateDesc(Long billId);
    }

    interface TariffRepo extends JpaRepository<TariffEntity, Long> {
        Optional<TariffEntity> findByConnectionType(ConnectionType connectionType);
    }

    interface NotificationRepo extends JpaRepository<NotificationEntity, Long> {
        List<NotificationEntity> findByUserIdOrUserIdIsNullOrderByCreatedAtDesc(Long userId);
    }

    interface SettingRepo extends JpaRepository<AppSettingEntity, String> {}
}
