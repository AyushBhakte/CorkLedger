package com.wineshop.repository;

import com.wineshop.entity.Supplier;
import com.wineshop.entity.enums.AccountStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<Supplier> findAllByOrderByNameAsc();

    List<Supplier> findByStatusOrderByNameAsc(AccountStatus status);
}
