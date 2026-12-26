package com.wineshop.repository;

import com.wineshop.entity.Brand;
import com.wineshop.entity.enums.AccountStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrandRepository extends JpaRepository<Brand, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    long countByStatus(AccountStatus status);

    @Query("SELECT b FROM Brand b " +
           "WHERE (:search IS NULL OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "       OR LOWER(COALESCE(b.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:status IS NULL OR b.status = :status) " +
           "ORDER BY b.name ASC")
    List<Brand> searchBrands(@Param("search") String search, @Param("status") AccountStatus status);
}
