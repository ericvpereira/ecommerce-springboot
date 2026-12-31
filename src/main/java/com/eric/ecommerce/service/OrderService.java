package com.eric.ecommerce.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eric.ecommerce.dto.OrderItemResponse;
import com.eric.ecommerce.dto.OrderResponse;
import com.eric.ecommerce.exceptions.EmptyCartException;
import com.eric.ecommerce.exceptions.InvalidOrderStatusTransitionException;
import com.eric.ecommerce.exceptions.OrderNotFoundException;
import com.eric.ecommerce.model.Cart;
import com.eric.ecommerce.model.CartItem;
import com.eric.ecommerce.model.Order;
import com.eric.ecommerce.model.OrderItem;
import com.eric.ecommerce.model.OrderStatus;
import com.eric.ecommerce.repository.OrderItemRepository;
import com.eric.ecommerce.repository.OrderRepository;

@Service
public class OrderService {

	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;
	private final CartService cartService;

	public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
			CartService cartService) {
		this.orderRepository = orderRepository;
		this.orderItemRepository = orderItemRepository;
		this.cartService = cartService;
	}

	@Transactional
	public Order checkout(String email) {

		Cart cart = cartService.getOrCreateCart(email);

		if (cart.getItems().isEmpty()) {

			throw new EmptyCartException("Não é possível finalizar um carrinho vazio");

		}

		Order order = new Order();

		order.setUser(cart.getUser());

		order.setDataCriacao(LocalDateTime.now());

		order.setStatus(OrderStatus.CREATED);

		BigDecimal total = BigDecimal.ZERO;

		for (CartItem item : cart.getItems()) {

			BigDecimal subtotal = item.getProduct().getPreco().multiply(BigDecimal.valueOf(item.getQuantidade()));

			total = total.add(subtotal);

		}

		order.setTotal(total);

		Order savedOrder = orderRepository.save(order);

		for (CartItem item : cart.getItems()) {

			OrderItem orderItem = new OrderItem();

			orderItem.setOrder(savedOrder);
			orderItem.setProduct(item.getProduct());
			orderItem.setQuantidade(item.getQuantidade());
			orderItem.setPrecoUnitario(item.getProduct().getPreco());

			orderItemRepository.save(orderItem);
			savedOrder.getItems().add(orderItem);

		}

		cartService.clearCart(email);

		return savedOrder;

	}

	public OrderResponse toResponse(Order order) {

		List<OrderItemResponse> itemsResponse = new ArrayList<>();

		for (OrderItem item : order.getItems()) {

			OrderItemResponse itemResponse = new OrderItemResponse();
			itemResponse.setProductId(item.getProduct().getId());
			itemResponse.setNome(item.getProduct().getNome());
			itemResponse.setPrecoUnitario(item.getPrecoUnitario());
			itemResponse.setQuantidade(item.getQuantidade());
			BigDecimal subtotal = item.getPrecoUnitario().multiply(BigDecimal.valueOf(item.getQuantidade()));
			itemResponse.setSubtotal(subtotal);
			itemsResponse.add(itemResponse);

		}

		OrderResponse response = new OrderResponse();

		response.setId(order.getId());
		response.setDataCriacao(order.getDataCriacao());
		response.setStatus(order.getStatus());
		response.setTotal(order.getTotal());
		response.setItems(itemsResponse);

		return response;

	}

	@Transactional(readOnly = true)
	public List<OrderResponse> findMyOrders(String email) {

		List<Order> orders = orderRepository.findByUser_EmailOrderByDataCriacaoDesc(email);

		List<OrderResponse> responses = new ArrayList<>();

		for (Order order : orders) {

			OrderResponse response = toResponse(order);

			responses.add(response);

		}

		return responses;

	}

	@Transactional(readOnly = true)
	public OrderResponse findMyOrderById(String email, Integer orderId) {

		Optional<Order> orderOptional = orderRepository.findByIdAndUser_Email(orderId, email);

		Order order = orderOptional.orElseThrow(() -> new OrderNotFoundException("Pedido não encontrado"));

		return toResponse(order);

	}

	private void validateStatusTransition(OrderStatus currentStatus, OrderStatus newStatus) {

		if (currentStatus == OrderStatus.CREATED && newStatus == OrderStatus.PAID) {

			return;

		}

		if (currentStatus == OrderStatus.PAID && newStatus == OrderStatus.COMPLETED) {

			return;

		}

		throw new InvalidOrderStatusTransitionException(
				"Não é possível alterar o status de " + currentStatus + " para " + newStatus);

	}

	@Transactional
	public OrderResponse updateStatus(Integer orderId, OrderStatus newStatus) {

		Order order = orderRepository.findById(orderId)
				.orElseThrow(() -> new OrderNotFoundException("Pedido não encontrado"));

		validateStatusTransition(order.getStatus(), newStatus);

		order.setStatus(newStatus);

		Order pedidoSalvo = orderRepository.save(order);

		return toResponse(pedidoSalvo);

	}

};