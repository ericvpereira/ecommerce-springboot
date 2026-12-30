package com.eric.ecommerce.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.eric.ecommerce.dto.OrderItemResponse;
import com.eric.ecommerce.dto.OrderResponse;
import com.eric.ecommerce.exceptions.EmptyCartException;
import com.eric.ecommerce.exceptions.OrderNotFoundException;
import com.eric.ecommerce.model.AppUser;
import com.eric.ecommerce.model.Order;
import com.eric.ecommerce.model.OrderStatus;
import com.eric.ecommerce.model.Role;
import com.eric.ecommerce.security.JwtAuthenticationFilter;
import com.eric.ecommerce.service.OrderService;

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
public class OrderControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OrderService orderService;

	@MockitoBean
	private JwtAuthenticationFilter jwtAuthenticationFilter;

	@Test
	void deveRealizarCheckoutComSucesso() throws Exception {

		String email = "usuario@email.com";

		AppUser user = new AppUser(1, "Eric", email, "123456", Role.USER);

		Order order = new Order(1, user, LocalDateTime.now(), OrderStatus.CREATED, new BigDecimal("7000.00"),
				new ArrayList<>());

		OrderResponse response = new OrderResponse(1, order.getDataCriacao(), OrderStatus.CREATED,
				new BigDecimal("7000.00"), new ArrayList<>());

		when(orderService.checkout(email)).thenReturn(order);

		when(orderService.toResponse(order)).thenReturn(response);

		TestingAuthenticationToken authentication = new TestingAuthenticationToken(email, null, "ROLE_USER");

		mockMvc.perform(post("/api/orders/checkout").principal(authentication)).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.status").value("CREATED"))
				.andExpect(jsonPath("$.total").value(7000.00)).andExpect(jsonPath("$.items").isArray());

		verify(orderService).checkout(email);

		verify(orderService).toResponse(order);

	}

	@Test
	void deveRetornarBadRequestQuandoCarrinhoEstiverVazio() throws Exception {

		String email = "usuario@email.com";

		when(orderService.checkout(email))
				.thenThrow(new EmptyCartException("Não é possível finalizar um carrinho vazio"));

		TestingAuthenticationToken authentication = new TestingAuthenticationToken(email, null, "ROLE_USER");

		mockMvc.perform(post("/api/orders/checkout").principal(authentication)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.message").value("Carrinho vazio"))
				.andExpect(jsonPath("$.errors.cart").value("Não é possível finalizar um carrinho vazio"));

		verify(orderService).checkout(email);
		verify(orderService, never()).toResponse(any(Order.class));

	}

	@Test
	void deveListarPedidosDoUsuarioComSucesso() throws Exception {

		String email = "usuario@email.com";

		OrderResponse response1 = new OrderResponse(1, LocalDateTime.now().minusDays(1), OrderStatus.CREATED,
				new BigDecimal("3500.00"), List.of());

		OrderResponse response2 = new OrderResponse(2, LocalDateTime.now(), OrderStatus.PAID, new BigDecimal("250.00"),
				List.of());

		when(orderService.findMyOrders(email)).thenReturn(List.of(response2, response1));

		TestingAuthenticationToken authentication = new TestingAuthenticationToken(email, null, "ROLE_USER");

		mockMvc.perform(get("/api/orders").principal(authentication)).andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray()).andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].id").value(2)).andExpect(jsonPath("$[0].status").value("PAID"))
				.andExpect(jsonPath("$[0].total").value(250.00)).andExpect(jsonPath("$[1].id").value(1))
				.andExpect(jsonPath("$[1].status").value("CREATED")).andExpect(jsonPath("$[1].total").value(3500.00));

		verify(orderService).findMyOrders(email);

	}

	@Test
	void deveRetornarListaVaziaQuandoUsuarioNaoPossuirPedidos() throws Exception {

		String email = "usuario@email.com";

		when(orderService.findMyOrders(email)).thenReturn(List.of());

		TestingAuthenticationToken authentication = new TestingAuthenticationToken(email, null, "ROLE_USER");

		mockMvc.perform(get("/api/orders").principal(authentication)).andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray()).andExpect(jsonPath("$").isEmpty())
				.andExpect(jsonPath("$.length()").value(0));

		verify(orderService).findMyOrders(email);

	}

	@Test
	void deveBuscarPedidoPorIdComSucesso() throws Exception {

		String email = "usuario@email.com";

		Integer orderId = 1;

		OrderItemResponse itemResponse = new OrderItemResponse(1, "Notebook", new BigDecimal("3500.00"), 2,
				new BigDecimal("7000.00"));

		OrderResponse response = new OrderResponse(orderId, LocalDateTime.now(), OrderStatus.CREATED,
				new BigDecimal("7000.00"), List.of(itemResponse));

		when(orderService.findMyOrderById(email, orderId)).thenReturn(response);

		TestingAuthenticationToken authentication = new TestingAuthenticationToken(email, null, "ROLE_USER");

		mockMvc.perform(get("/api/orders/{orderId}", orderId).principal(authentication)).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.status").value("CREATED"))
				.andExpect(jsonPath("$.total").value(7000.00)).andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].productId").value(1))
				.andExpect(jsonPath("$.items[0].nome").value("Notebook"))
				.andExpect(jsonPath("$.items[0].quantidade").value(2))
				.andExpect(jsonPath("$.items[0].subtotal").value(7000.00))
				.andExpect(jsonPath("$.items[0].precoUnitario").value(3500.00));

		verify(orderService).findMyOrderById(email, orderId);

	}

	@Test
	void deveRetornarNotFoundQuandoPedidoNaoForEncontrado() throws Exception {

		String email = "usuario@email.com";

		Integer orderId = 999;

		when(orderService.findMyOrderById(email, orderId))
				.thenThrow(new OrderNotFoundException("Pedido não encontrado"));

		TestingAuthenticationToken authentication = new TestingAuthenticationToken(email, null, "ROLE_USER");

		mockMvc.perform(get("/api/orders/{orderId}", orderId).principal(authentication))
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Pedido não encontrado"))
				.andExpect(jsonPath("$.errors.order").value("Pedido não encontrado"));

		verify(orderService).findMyOrderById(email, orderId);

	}

}
