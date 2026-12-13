package com.eric.ecommerce.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.eric.ecommerce.dto.OrderResponse;
import com.eric.ecommerce.exceptions.EmptyCartException;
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

}
