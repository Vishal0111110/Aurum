package com.example.domain.repository;

import com.example.domain.entity.OrderExecution;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderExecutionRepository extends JpaRepository<OrderExecution, Long> {
}
