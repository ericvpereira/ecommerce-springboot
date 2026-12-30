package com.eric.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.eric.ecommerce.dto.OrderResponse;
import com.eric.ecommerce.exceptions.OrderNotFoundException;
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

	@Test
	void deveListarSomentePedidosDoProprioUsuario() {

		String email1 = "eric@historico.com";

		String email2 = "joao@historico.com";

		AppUser user1 = new AppUser(null, "Eric", email1, "123456", Role.USER);

		userRepository.save(user1);

		AppUser user2 = new AppUser(null, "João", email2, "123456", Role.USER);

		userRepository.save(user2);

		Categoria tecnologia = new Categoria(null, "Tecnologia");

		Categoria categoriaSalva = categoriaRepository.save(tecnologia);

		Product notebook = new Product(null, categoriaSalva, "Notebook", new BigDecimal("3500.00"));

		Product notebookSalvo = productRepository.save(notebook);

		cartService.addProduct(email1, notebookSalvo.getId(), 2);

		cartService.addProduct(email2, notebookSalvo.getId(), 1);

		Order order1 = orderService.checkout(email1);

		Order order2 = orderService.checkout(email2);

		List<OrderResponse> resultado1 = orderService.findMyOrders(email1);

		List<OrderResponse> resultado2 = orderService.findMyOrders(email2);

		assertEquals(1, resultado1.size());
		assertEquals(1, resultado2.size());

		assertEquals(order1.getId(), resultado1.get(0).getId());
		assertEquals(order2.getId(), resultado2.get(0).getId());

		assertEquals(OrderStatus.CREATED, resultado1.get(0).getStatus());
		assertEquals(OrderStatus.CREATED, resultado2.get(0).getStatus());

		assertEquals(0, new BigDecimal("7000.00").compareTo(resultado1.get(0).getTotal()));

		assertEquals(0, new BigDecimal("3500.00").compareTo(resultado2.get(0).getTotal()));

		assertNotEquals(resultado1.get(0).getId(), resultado2.get(0).getId());

	}

	@Test
	void deveListarPedidosDoMaisRecenteParaOMaisAntigo() {

		String email = "ordenacao@email.com";

		AppUser user = new AppUser(null, "Eric", email, "123456", Role.USER);

		AppUser usuarioSalvo = userRepository.save(user);

		Order order1 = new Order(null, usuarioSalvo, LocalDateTime.of(2026, 12, 10, 10, 0), OrderStatus.CREATED,
				BigDecimal.ZERO, new ArrayList<>());

		Order order2 = new Order(null, usuarioSalvo, LocalDateTime.of(2026, 12, 20, 20, 0), OrderStatus.CREATED,
				BigDecimal.ZERO, new ArrayList<>());

		Order order3 = new Order(null, usuarioSalvo, LocalDateTime.of(2026, 12, 15, 15, 0), OrderStatus.CREATED,
				BigDecimal.ZERO, new ArrayList<>());

		Order pedido1Salvo = orderRepository.save(order1);

		Order pedido2Salvo = orderRepository.save(order2);

		Order pedido3Salvo = orderRepository.save(order3);

		List<OrderResponse> resultado = orderService.findMyOrders(email);

		assertEquals(3, resultado.size());

		assertEquals(pedido2Salvo.getId(), resultado.get(0).getId());

		assertEquals(pedido3Salvo.getId(), resultado.get(1).getId());

		assertEquals(pedido1Salvo.getId(), resultado.get(2).getId());

		assertEquals(pedido2Salvo.getDataCriacao(), resultado.get(0).getDataCriacao());

		assertEquals(pedido3Salvo.getDataCriacao(), resultado.get(1).getDataCriacao());

		assertEquals(pedido1Salvo.getDataCriacao(), resultado.get(2).getDataCriacao());

	}

	@Test
	void deveImpedirConsultaDePedidoPertencenteAOutroUsuario() {

		String email1 = "eric@pedido.com";

		String email2 = "joao@pedido.com";

		AppUser user1 = new AppUser(null, "Eric", email1, "123456", Role.USER);

		userRepository.save(user1);

		AppUser user2 = new AppUser(null, "João", email2, "123456", Role.USER);

		userRepository.save(user2);

		Categoria categoria = new Categoria(null, "Computadores");

		Categoria categoriaSalva = categoriaRepository.save(categoria);

		Product notebook = new Product(null, categoriaSalva, "Notebook", new BigDecimal("3500.00"));

		Product notebookSalvo = productRepository.save(notebook);

		cartService.addProduct(email1, notebookSalvo.getId(), 2);

		Order order = orderService.checkout(email1);

		Integer orderId = order.getId();

		OrderResponse resultado = orderService.findMyOrderById(email1, orderId);

		assertEquals(orderId, resultado.getId());

		assertEquals(OrderStatus.CREATED, resultado.getStatus());

		assertEquals(0, new BigDecimal("7000.00").compareTo(resultado.getTotal()));

		OrderNotFoundException exception = assertThrows(OrderNotFoundException.class,
				() -> orderService.findMyOrderById(email2, orderId));

		assertEquals("Pedido não encontrado", exception.getMessage());

	}

}
