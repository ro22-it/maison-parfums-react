package ru.maisonparfums.perfume;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PerfumeRepository extends JpaRepository<Perfume, Long>, JpaSpecificationExecutor<Perfume> {

    @Query("SELECT DISTINCT p.brand FROM Perfume p ORDER BY p.brand")
    List<String> findAllBrands();
}
