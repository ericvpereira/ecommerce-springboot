package com.eric.ecommerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eric.ecommerce.model.Order;

public interface OrderRepository extends JpaRepository<Order, Integer> {

	List<Order> findByUser_Email(String email);

	List<Order> findByUser_EmailOrderByDataCriacaoDesc(String email);

	Optional<Order> findByIdAndUser_Email(Integer orderId, String email);

}