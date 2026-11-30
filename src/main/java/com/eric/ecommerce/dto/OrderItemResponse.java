package com.eric.ecommerce.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

public class OrderItemResponse {

	@Schema(description = "Identificador do produto", example = "1")
	private Integer productId;

	@Schema(description = "Nome do produto", example = "Notebook")
	private String nome;

	@Schema(description = "Preço unitário registrado no pedido", example = "3500.00")
	private BigDecimal precoUnitario;

	@Schema(description = "Quantidade comprada", example = "2")
	private Integer quantidade;

	@Schema(description = "Subtotal do item", example = "7000.00")
	private BigDecimal subtotal;

	public OrderItemResponse() {

	}

	public OrderItemResponse(Integer productId, String nome, BigDecimal precoUnitario, Integer quantidade,
			BigDecimal subtotal) {
		this.productId = productId;
		this.nome = nome;
		this.precoUnitario = precoUnitario;
		this.quantidade = quantidade;
		this.subtotal = subtotal;
	}

	public Integer getProductId() {
		return productId;
	}

	public void setProductId(Integer productId) {
		this.productId = productId;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public BigDecimal getPrecoUnitario() {
		return precoUnitario;
	}

	public void setPrecoUnitario(BigDecimal precoUnitario) {
		this.precoUnitario = precoUnitario;
	}

	public Integer getQuantidade() {
		return quantidade;
	}

	public void setQuantidade(Integer quantidade) {
		this.quantidade = quantidade;
	}

	public BigDecimal getSubtotal() {
		return subtotal;
	}

	public void setSubtotal(BigDecimal subtotal) {
		this.subtotal = subtotal;
	}

}
