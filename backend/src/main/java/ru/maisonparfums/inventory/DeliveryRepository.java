package ru.maisonparfums.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    boolean existsByDeliveryNumber(String deliveryNumber);
}
