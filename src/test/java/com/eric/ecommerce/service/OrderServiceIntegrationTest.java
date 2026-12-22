package com.eric.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.eric.ecommerce.model.AppUser;
import com.eric.ecommerce.model.Cart;
import com.eric.ecommerce.model.CartItem;
import com.eric.ecommerce.model.Categoria;
import com.eric.ecommerce.model.Order;
import com.eric.ecommerce.model.OrderItem;
import com.eric.ecommerce.model.OrderStatus;
import com.eric.ecommerce.model.Product;
import com.eric.ecommerce.model.Role;
import com.eric.ecommerce.repository.CartItemRepository;
import com.eric.ecommerce.repository.CategoriaRepository;
import com.eric.ecommerce.repository.OrderItemRepository;
import com.eric.ecommerce.repository.OrderRepository;
import com.eric.ecommerce.repository.ProductRepository;
import com.eric.ecommerce.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
public class OrderServiceIntegrationTest {

	@Autowired
	private OrderService orderService;

	@MockitoSpyBean
	private CartService cartService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private OrderItemRepository orderItemRepository;

	@Autowired
	private CartItemRepository cartItemRepository;

	@Test
	void deveRealizarCheckoutEPersistirPedidoNoBanco() {

		String email = "checkout@email.com";

		AppUser user = new AppUser(null, "Eric", email, "123456", Role.USER);

		userRepository.save(user);

		Categoria informatica = new Categoria(null, "Informática");

		Categoria informaticaSalvo = categoriaRepository.save(informatica);

		Product notebook = new Product(null, informaticaSalvo, "Notebook", new BigDecimal("3500.00"));

		Product notebookSalvo = productRepository.save(notebook);

		Product mouse = new Product(null, informaticaSalvo, "Mouse", new BigDecimal("250.00"));

		Product mouseSalvo = productRepository.save(mouse);

		cartService.addProduct(email, notebookSalvo.getId(), 2);

		cartService.addProduct(email, mouseSalvo.getId(), 1);

		Cart cart = cartService.getOrCreateCart(email);

		Integer cartId = cart.getId();

		Order resultado = orderService.checkout(email);

		assertNotNull(resultado.getId());

		assertNotNull(resultado.getDataCriacao());

		assertEquals(OrderStatus.CREATED, resultado.getStatus());

		assertEquals(new BigDecimal("7250.00"), resultado.getTotal());

		assertEquals(2, resultado.getItems().size());

		assertEquals(email, resultado.getUser().getEmail());

		Order pedidoSalvo = orderRepository.findById(resultado.getId()).orElseThrow();

		assertEquals(resultado.getId(), pedidoSalvo.getId());

		assertEquals(OrderStatus.CREATED, pedidoSalvo.getStatus());

		assertEquals(0, new BigDecimal("7250.00").compareTo(pedidoSalvo.getTotal()));

		List<OrderItem> itensSalvos = orderItemRepository.findByOrder_Id(resultado.getId());

		assertEquals(2, itensSalvos.size());

		assertTrue(cartItemRepository.findByCart_IdAndProduct_Id(cartId, notebookSalvo.getId()).isEmpty());

		assertTrue(cartItemRepository.findByCart_IdAndProduct_Id(cartId, mouseSalvo.getId()).isEmpty());

	}

	@Test
	void deveRealizarRollbackQuandoOcorrerErroNoCheckout() {

		String email = "rollback@email.com";

		AppUser user = new AppUser(null, "Eric", email, "123456", Role.USER);

		userRepository.save(user);

		Categoria eletronicos = new Categoria(null, "Eletrônicos");

		Categoria eletronicosSalva = categoriaRepository.save(eletronicos);

		Product notebook = new Product(null, eletronicosSalva, "Notebook", new BigDecimal("3500.00"));

		Product notebookSalvo = productRepository.save(notebook);

		cartService.addProduct(email, notebookSalvo.getId(), 2);

		Cart cart = cartService.getOrCreateCart(email);

		Integer cartId = cart.getId();

		long totalItensAntes = orderItemRepository.count();

		doAnswer(invocation -> {

			invocation.callRealMethod();

			orderRepository.flush();

			throw new RuntimeException("Erro simulado durante o checkout");
		}).when(cartService).clearCart(email);

		RuntimeException exception = assertThrows(RuntimeException.class, () -> orderService.checkout(email));

		assertEquals("Erro simulado durante o checkout", exception.getMessage());

		assertTrue(orderRepository.findByUser_Email(email).isEmpty());

		assertEquals(totalItensAntes, orderItemRepository.count());

		CartItem itemRestaurado = cartItemRepository.findByCart_IdAndProduct_Id(cartId, notebookSalvo.getId())
				.orElseThrow();

		assertEquals(2, itemRestaurado.getQuantidade());

		assertEquals(notebookSalvo.getId(), itemRestaurado.getProduct().getId());

	}
}
