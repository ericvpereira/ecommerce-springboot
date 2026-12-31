package com.eric.ecommerce.dto;

import com.eric.ecommerce.model.OrderStatus;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public class UpdateOrderStatusRequest {

	@NotNull
	@Schema(description = "Novo status do pedido", example = "PAID")
	private OrderStatus status;

	public UpdateOrderStatusRequest() {

	}

	public UpdateOrderStatusRequest(OrderStatus status) {
		this.status = status;
	}

	public OrderStatus getStatus() {
		return status;
	}

	public void setStatus(OrderStatus status) {
		this.status = status;
	}

}
