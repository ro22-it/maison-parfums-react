package ru.maisonparfums.inventory;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Batch b WHERE b.id = :id")
    Optional<Batch> findByIdForUpdate(@Param("id") Long id);

    /** Статистика остатков по ароматам: сумма доступного и ближайший срок годности. */
    @Query("SELECT b.perfumeId, SUM(CASE WHEN b.expiresAt >= :today THEN b.quantityAvailable ELSE 0 END), " +
            "MIN(CASE WHEN b.quantityAvailable > 0 AND b.expiresAt >= :today THEN b.expiresAt END) " +
            "FROM Batch b GROUP BY b.perfumeId")
    List<Object[]> findStockStats(@Param("today") LocalDate today);

    @Query("SELECT b.perfumeId, SUM(CASE WHEN b.expiresAt >= :today THEN b.quantityAvailable ELSE 0 END), " +
            "MIN(CASE WHEN b.quantityAvailable > 0 AND b.expiresAt >= :today THEN b.expiresAt END) " +
            "FROM Batch b WHERE b.perfumeId IN :ids GROUP BY b.perfumeId")
    List<Object[]> findSelectedStockStats(@Param("ids") List<Long> ids, @Param("today") LocalDate today);

    /** Партии с остатком по аромату для FEFO-списания, с блокировкой строк (SELECT ... FOR UPDATE). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Batch b WHERE b.perfumeId = :perfumeId AND b.quantityAvailable > 0 " +
            "ORDER BY b.expiresAt ASC, b.id ASC")
    List<Batch> findAvailableForUpdate(@Param("perfumeId") Long perfumeId);

    @Query("SELECT b FROM Batch b JOIN FETCH b.deliveryItem di JOIN FETCH di.delivery d " +
            "WHERE b.expiresAt BETWEEN :today AND :deadline AND b.quantityAvailable > 0 " +
            "ORDER BY b.expiresAt ASC, b.id ASC")
    List<Batch> findExpiring(@Param("today") LocalDate today, @Param("deadline") LocalDate deadline);

    @Query("SELECT b FROM Batch b JOIN FETCH b.deliveryItem di JOIN FETCH di.delivery d " +
            "ORDER BY b.perfumeId, b.expiresAt ASC, b.id ASC")
    List<Batch> findAllWithDelivery();
}
