package com.eric.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.eric.ecommerce.model.OrderStatus;

import io.swagger.v3.oas.annotations.media.Schema;

public class OrderResponse {

	@Schema(description = "Identificador do pedido", example = "1")
	private Integer id;

	@Schema(description = "Data e hora de criação do pedido")
	private LocalDateTime dataCriacao;

	@Schema(description = "Status atual do pedido", example = "CREATED")
	private OrderStatus status;

	@Schema(description = "Valor total do pedido", example = "7250.00")
	private BigDecimal total;

	@Schema(description = "Itens do pedido")
	private List<OrderItemResponse> items;

	public OrderResponse() {

	}

	public OrderResponse(Integer id, LocalDateTime dataCriacao, OrderStatus status, BigDecimal total,
			List<OrderItemResponse> items) {
		this.id = id;
		this.dataCriacao = dataCriacao;
		this.status = status;
		this.total = total;
		this.items = items;
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public LocalDateTime getDataCriacao() {
		return dataCriacao;
	}

	public void setDataCriacao(LocalDateTime dataCriacao) {
		this.dataCriacao = dataCriacao;
	}

	public OrderStatus getStatus() {
		return status;
	}

	public void setStatus(OrderStatus status) {
		this.status = status;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public void setTotal(BigDecimal total) {
		this.total = total;
	}

	public List<OrderItemResponse> getItems() {
		return items;
	}

	public void setItems(List<OrderItemResponse> items) {
		this.items = items;
	}

}
