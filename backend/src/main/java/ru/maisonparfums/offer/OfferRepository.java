package ru.maisonparfums.offer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OfferRepository extends JpaRepository<Offer, Long> {

    @Query("SELECT o FROM Offer o JOIN FETCH o.store WHERE o.perfumeId = :perfumeId ORDER BY o.checkedAt DESC")
    List<Offer> findByPerfumeId(@Param("perfumeId") Long perfumeId);

    @Query("SELECT o FROM Offer o JOIN FETCH o.store WHERE o.perfumeId IN :ids ORDER BY o.checkedAt DESC, o.id DESC")
    List<Offer> findByPerfumeIds(@Param("ids") List<Long> ids);

    @Query("SELECT o FROM Offer o WHERE o.perfumeId = :perfumeId AND o.store.id = :storeId AND o.volumeMl = :volumeMl AND o.packaging = 'BOTTLE'")
    Optional<Offer> findCurrent(@Param("perfumeId") Long perfumeId, @Param("storeId") Long storeId,
                                @Param("volumeMl") int volumeMl);

    @Query("SELECT o FROM Offer o JOIN FETCH o.store WHERE o.store.id = :storeId")
    List<Offer> findByStoreId(@Param("storeId") Long storeId);

    /** Актуальная цена аромата: цены предложений от новых к старым; берётся первая. */
    @Query("SELECT o.price FROM Offer o WHERE o.perfumeId = :perfumeId AND o.status = 'ACTIVE' AND o.packaging = 'BOTTLE' ORDER BY o.checkedAt DESC")
    List<BigDecimal> findLatestPrice(@Param("perfumeId") Long perfumeId);
}
