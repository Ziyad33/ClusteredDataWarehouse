package com.progressoft.datawarehouse.repository;

import com.progressoft.datawarehouse.entity.Deal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DealRepository extends JpaRepository<Deal, Long> {

    boolean existsByDealUniqueId(String dealUniqueId);
}
