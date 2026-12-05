package com.eric.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eric.ecommerce.exceptions.EmptyCartException;
import com.eric.ecommerce.model.AppUser;
import com.eric.ecommerce.model.Cart;
import com.eric.ecommerce.model.CartItem;
import com.eric.ecommerce.model.Order;
import com.eric.ecommerce.model.OrderItem;
import com.eric.ecommerce.model.OrderStatus;
import com.eric.ecommerce.model.Product;
import com.eric.ecommerce.model.Role;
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

	@Test
	void deveRealizarCheckoutComSucesso() {

		String email = "usuario@email.com";

		AppUser user = new AppUser(1, "Eric", email, "123456", Role.USER);

		Cart cart = new Cart();
		cart.setId(1);
		cart.setUser(user);

		Product notebook = new Product(1, null, "Notebook", new BigDecimal("3500.00"));

		Product mouse = new Product(2, null, "Mouse", new BigDecimal("250.00"));

		CartItem item1 = new CartItem(1, cart, notebook, 2);

		CartItem item2 = new CartItem(2, cart, mouse, 1);

		cart.getItems().add(item1);
		cart.getItems().add(item2);

		when(cartService.getOrCreateCart(email)).thenReturn(cart);

		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Order resultado = orderService.checkout(email);

		assertEquals(OrderStatus.CREATED, resultado.getStatus());
		assertEquals(new BigDecimal("7250.00"), resultado.getTotal());
		assertEquals(2, resultado.getItems().size());
		assertEquals(user, resultado.getUser());
		assertEquals(new BigDecimal("3500.00"), resultado.getItems().get(0).getPrecoUnitario());
		assertEquals(2, resultado.getItems().get(0).getQuantidade());

		verify(orderRepository).save(any(Order.class));
		verify(orderItemRepository, times(2)).save(any(OrderItem.class));
		verify(cartService).clearCart(email);
		verify(cartService).getOrCreateCart(email);

	}

}
