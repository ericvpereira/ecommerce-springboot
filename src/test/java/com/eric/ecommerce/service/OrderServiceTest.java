package com.eric.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eric.ecommerce.exceptions.EmptyCartException;
import com.eric.ecommerce.model.Cart;
import com.eric.ecommerce.model.Order;
import com.eric.ecommerce.repository.OrderItemRepository;
import com.eric.ecommerce.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private OrderItemRepository orderItemRepository;

	@Mock
	private CartService cartService;

	@InjectMocks
	private OrderService orderService;

	@Test
	void deveLancarExcecaoQuandoCarrinhoEstiverVazio() {

		String email = "usuario@email.com";

		Cart cart = new Cart();

		when(cartService.getOrCreateCart(email)).thenReturn(cart);

		assertThrows(EmptyCartException.class, () -> orderService.checkout(email));

		verify(cartService).getOrCreateCart(email);

		verify(orderRepository, never()).save(any(Order.class));

		verify(cartService, never()).clearCart(email);
	}

}
