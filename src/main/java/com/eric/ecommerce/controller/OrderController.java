package com.eric.ecommerce.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eric.ecommerce.dto.OrderResponse;
import com.eric.ecommerce.dto.UpdateOrderStatusRequest;
import com.eric.ecommerce.model.Order;
import com.eric.ecommerce.model.OrderStatus;
import com.eric.ecommerce.service.OrderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

	private final OrderService orderService;

	public OrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	@PostMapping("/checkout")
	public ResponseEntity<OrderResponse> checkout(Authentication authentication) {

		String email = authentication.getName();

		Order order = orderService.checkout(email);

		OrderResponse response = orderService.toResponse(order);

		return ResponseEntity.ok(response);

	}

	@Operation(summary = "Listar meus pedidos", description = "Retorna os pedidos do usuário autenticado, ordenados do mais recente para o mais antigo.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Pedidos listados com sucesso"),
			@ApiResponse(responseCode = "401", description = "Usuário não autenticado") })
	@GetMapping
	public ResponseEntity<List<OrderResponse>> findMyOrders(Authentication authentication) {

		String email = authentication.getName();

		List<OrderResponse> responses = orderService.findMyOrders(email);

		return ResponseEntity.ok(responses);

	}

	@GetMapping("/{orderId}")
	public ResponseEntity<OrderResponse> findMyOrderById(Authentication authentication, @PathVariable Integer orderId) {

		String email = authentication.getName();

		OrderResponse response = orderService.findMyOrderById(email, orderId);

		return ResponseEntity.ok(response);

	}

	@PatchMapping("/{orderId}/status")
	public ResponseEntity<OrderResponse> updateStatus(@PathVariable Integer orderId,
			@RequestBody @Valid UpdateOrderStatusRequest request) {

		OrderStatus newStatus = request.getStatus();

		OrderResponse response = orderService.updateStatus(orderId, newStatus);

		return ResponseEntity.ok(response);

	}

}
