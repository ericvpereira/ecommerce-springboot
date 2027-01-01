package com.eric.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eric.ecommerce.dto.OrderResponse;
import com.eric.ecommerce.exceptions.EmptyCartException;
import com.eric.ecommerce.exceptions.InvalidOrderStatusTransitionException;
import com.eric.ecommerce.exceptions.OrderNotFoundException;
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

	@Test
	void deveConverterPedidoParaResponseComTotalCorreto() {

		Order order = new Order();

		order.setId(1);
		order.setDataCriacao(LocalDateTime.now());
		order.setStatus(OrderStatus.CREATED);
		order.setTotal(new BigDecimal("7250.00"));

		Product notebook = new Product(1, null, "Notebook", new BigDecimal("4000.00"));

		Product mouse = new Product(2, null, "Mouse", new BigDecimal("300.00"));

		OrderItem item1 = new OrderItem(1, order, notebook, 2, new BigDecimal("3500.00"));

		OrderItem item2 = new OrderItem(2, order, mouse, 1, new BigDecimal("250.00"));

		order.getItems().add(item1);
		order.getItems().add(item2);

		OrderResponse response = orderService.toResponse(order);

		assertEquals(1, response.getId());

		assertEquals(OrderStatus.CREATED, response.getStatus());

		assertEquals(new BigDecimal("7250.00"), response.getTotal());

		assertEquals(2, response.getItems().size());

		assertEquals(order.getDataCriacao(), response.getDataCriacao());

		assertEquals(new BigDecimal("3500.00"), response.getItems().get(0).getPrecoUnitario());

		assertEquals(new BigDecimal("250.00"), response.getItems().get(1).getPrecoUnitario());

		assertEquals(new BigDecimal("7000.00"), response.getItems().get(0).getSubtotal());

		assertEquals(new BigDecimal("250.00"), response.getItems().get(1).getSubtotal());

	}

	@Test
	void deveManterCarrinhoQuandoOcorrerErroNoCheckout() {

		String email = "usuario@email.com";

		AppUser user = new AppUser(1, "Eric", email, "123456", Role.USER);

		Cart cart = new Cart();
		cart.setId(1);
		cart.setUser(user);

		Product notebook = new Product(1, null, "Notebook", new BigDecimal("3500.00"));

		CartItem item = new CartItem(1, cart, notebook, 2);

		cart.getItems().add(item);

		when(cartService.getOrCreateCart(email)).thenReturn(cart);

		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		when(orderItemRepository.save(any(OrderItem.class)))
				.thenThrow(new RuntimeException("Erro ao salvar item do pedido"));

		RuntimeException exception = assertThrows(RuntimeException.class, () -> orderService.checkout(email));

		assertEquals("Erro ao salvar item do pedido", exception.getMessage());

		verify(cartService).getOrCreateCart(email);
		verify(orderRepository).save(any(Order.class));
		verify(orderItemRepository).save(any(OrderItem.class));

		verify(cartService, never()).clearCart(email);

		assertEquals(1, cart.getItems().size());
		assertEquals(2, cart.getItems().get(0).getQuantidade());

	}

	@Test
	void deveListarPedidosDoUsuarioComSucesso() {

		String email = "usuario@email.com";

		AppUser user = new AppUser(1, "Eric", email, "123456", Role.USER);

		Order order1 = new Order(1, user, LocalDateTime.now().minusDays(1), OrderStatus.CREATED,
				new BigDecimal("3500.00"), new ArrayList<>());

		Order order2 = new Order(2, user, LocalDateTime.now(), OrderStatus.PAID, new BigDecimal("250.00"),
				new ArrayList<>());

		when(orderRepository.findByUser_EmailOrderByDataCriacaoDesc(email)).thenReturn(List.of(order2, order1));

		List<OrderResponse> resultado = orderService.findMyOrders(email);

		assertEquals(2, resultado.size());

		assertEquals(2, resultado.get(0).getId());
		assertEquals(1, resultado.get(1).getId());

		assertEquals(OrderStatus.PAID, resultado.get(0).getStatus());
		assertEquals(OrderStatus.CREATED, resultado.get(1).getStatus());

		assertEquals(new BigDecimal("250.00"), resultado.get(0).getTotal());
		assertEquals(new BigDecimal("3500.00"), resultado.get(1).getTotal());

		verify(orderRepository).findByUser_EmailOrderByDataCriacaoDesc(email);

	}

	@Test
	void deveRetornarListaVaziaQuandoUsuarioNaoPossuirPedidos() {

		String email = "usuario@email.com";

		when(orderRepository.findByUser_EmailOrderByDataCriacaoDesc(email)).thenReturn(List.of());

		List<OrderResponse> resultado = orderService.findMyOrders(email);

		assertTrue(resultado.isEmpty());

		verify(orderRepository).findByUser_EmailOrderByDataCriacaoDesc(email);

	}

	@Test
	void deveBuscarPedidoPorIdComSucesso() {

		String email = "usuario@email.com";

		Integer orderId = 1;

		AppUser user = new AppUser(1, "Eric", email, "123456", Role.USER);

		Order order = new Order(1, user, LocalDateTime.now(), OrderStatus.CREATED, new BigDecimal("7000.00"),
				new ArrayList<>());

		Product product = new Product(1, null, "Notebook", new BigDecimal("3500.00"));

		OrderItem item = new OrderItem(1, order, product, 2, new BigDecimal("3500.00"));

		order.getItems().add(item);

		when(orderRepository.findByIdAndUser_Email(orderId, email)).thenReturn(Optional.of(order));

		OrderResponse resultado = orderService.findMyOrderById(email, orderId);

		assertEquals(orderId, resultado.getId());

		assertEquals(OrderStatus.CREATED, resultado.getStatus());

		assertEquals(new BigDecimal("7000.00"), resultado.getTotal());

		assertEquals(1, resultado.getItems().size());

		assertEquals("Notebook", resultado.getItems().get(0).getNome());

		assertEquals(2, resultado.getItems().get(0).getQuantidade());

		assertEquals(new BigDecimal("7000.00"), resultado.getItems().get(0).getSubtotal());

		verify(orderRepository).findByIdAndUser_Email(orderId, email);

	}

	@Test
	void deveLancarExcecaoQuandoPedidoNaoForEncontrado() {

		String email = "usuario@email.com";

		Integer orderId = 999;

		when(orderRepository.findByIdAndUser_Email(orderId, email)).thenReturn(Optional.empty());

		OrderNotFoundException exception = assertThrows(OrderNotFoundException.class,
				() -> orderService.findMyOrderById(email, orderId));

		assertEquals("Pedido não encontrado", exception.getMessage());

		verify(orderRepository).findByIdAndUser_Email(orderId, email);

	}

	@Test
	void deveAtualizarStatusDeCreatedParaPaidComSucesso() {

		Integer orderId = 1;

		AppUser user = new AppUser(1, "Eric", "usuario@email.com", "123456", Role.USER);

		Order order = new Order(orderId, user, LocalDateTime.now(), OrderStatus.CREATED, new BigDecimal("7000.00"),
				new ArrayList<>());

		when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

		when(orderRepository.save(order)).thenReturn(order);

		OrderResponse resultado = orderService.updateStatus(orderId, OrderStatus.PAID);

		assertEquals(orderId, resultado.getId());

		assertEquals(OrderStatus.PAID, resultado.getStatus());

		assertEquals(OrderStatus.PAID, order.getStatus());

		assertEquals(new BigDecimal("7000.00"), resultado.getTotal());

		verify(orderRepository).findById(orderId);

		verify(orderRepository).save(order);

	}

	@Test
	void deveAtualizarStatusDePaidParaCompletedComSucesso() {

		Integer orderId = 1;

		AppUser user = new AppUser(1, "Eric", "usuario@email.com", "123456", Role.USER);

		Order order = new Order(orderId, user, LocalDateTime.now(), OrderStatus.PAID, new BigDecimal("7000.00"),
				new ArrayList<>());

		when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

		when(orderRepository.save(order)).thenReturn(order);

		OrderResponse resultado = orderService.updateStatus(orderId, OrderStatus.COMPLETED);

		assertEquals(orderId, resultado.getId());

		assertEquals(OrderStatus.COMPLETED, resultado.getStatus());

		assertEquals(OrderStatus.COMPLETED, order.getStatus());

		assertEquals(new BigDecimal("7000.00"), resultado.getTotal());

		verify(orderRepository).findById(orderId);

		verify(orderRepository).save(order);

	}

	@Test
	void deveImpedirTransicaoDeCreatedParaCompleted() {

		Integer orderId = 1;

		AppUser user = new AppUser(1, "Eric", "usuario@email.com", "123456", Role.USER);

		Order order = new Order(orderId, user, LocalDateTime.now(), OrderStatus.CREATED, new BigDecimal("7000.00"),
				new ArrayList<>());

		when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

		InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
				() -> orderService.updateStatus(orderId, OrderStatus.COMPLETED));

		assertEquals("Não é possível alterar o status de CREATED para COMPLETED", exception.getMessage());

		assertEquals(OrderStatus.CREATED, order.getStatus());

		verify(orderRepository).findById(orderId);

		verify(orderRepository, never()).save(any(Order.class));

	}

	@Test
	void deveImpedirTransicaoDePaidParaCreated() {

		Integer orderId = 1;

		AppUser user = new AppUser(1, "Eric", "usuario@email.com", "123456", Role.USER);

		Order order = new Order(orderId, user, LocalDateTime.now(), OrderStatus.PAID, new BigDecimal("7000.00"),
				new ArrayList<>());

		when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

		InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
				() -> orderService.updateStatus(orderId, OrderStatus.CREATED));

		assertEquals("Não é possível alterar o status de PAID para CREATED", exception.getMessage());

		assertEquals(OrderStatus.PAID, order.getStatus());

		verify(orderRepository).findById(orderId);

		verify(orderRepository, never()).save(any(Order.class));

	}

	@Test
	void deveImpedirAlteracaoDePedidoConcluido() {

		Integer orderId = 1;

		AppUser user = new AppUser(1, "Eric", "usuario@email.com", "123456", Role.USER);

		Order order = new Order(orderId, user, LocalDateTime.now(), OrderStatus.COMPLETED, new BigDecimal("7000.00"),
				new ArrayList<>());

		when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

		InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
				() -> orderService.updateStatus(orderId, OrderStatus.PAID));

		assertEquals("Não é possível alterar o status de COMPLETED para PAID", exception.getMessage());

		assertEquals(OrderStatus.COMPLETED, order.getStatus());

		verify(orderRepository).findById(orderId);

		verify(orderRepository, never()).save(any(Order.class));

	}

	@Test
	void deveImpedirAlteracaoDePedidoCancelado() {

		Integer orderId = 1;

		AppUser user = new AppUser(1, "Eric", "usuario@email.com", "123456", Role.USER);

		Order order = new Order(orderId, user, LocalDateTime.now(), OrderStatus.CANCELLED, new BigDecimal("7000.00"),
				new ArrayList<>());

		when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

		InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
				() -> orderService.updateStatus(orderId, OrderStatus.PAID));

		assertEquals("Não é possível alterar o status de CANCELLED para PAID", exception.getMessage());

		assertEquals(OrderStatus.CANCELLED, order.getStatus());

		verify(orderRepository).findById(orderId);

		verify(orderRepository, never()).save(any(Order.class));

	}

	@Test
	void deveImpedirAtualizacaoParaMesmoStatus() {

		Integer orderId = 1;

		AppUser user = new AppUser(1, "Eric", "usuario@email.com", "123456", Role.USER);

		Order order = new Order(orderId, user, LocalDateTime.now(), OrderStatus.PAID, new BigDecimal("7000.00"),
				new ArrayList<>());

		when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

		InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
				() -> orderService.updateStatus(orderId, OrderStatus.PAID));

		assertEquals("Não é possível alterar o status de PAID para PAID", exception.getMessage());

		assertEquals(OrderStatus.PAID, order.getStatus());

		verify(orderRepository).findById(orderId);

		verify(orderRepository, never()).save(any(Order.class));

	}

	@Test
	void deveLancarExcecaoAoAtualizarPedidoInexistente() {

		Integer orderId = 999;

		when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

		OrderNotFoundException exception = assertThrows(OrderNotFoundException.class,
				() -> orderService.updateStatus(orderId, OrderStatus.PAID));

		assertEquals("Pedido não encontrado", exception.getMessage());

		verify(orderRepository).findById(orderId);

		verify(orderRepository, never()).save(any(Order.class));

	}

}
