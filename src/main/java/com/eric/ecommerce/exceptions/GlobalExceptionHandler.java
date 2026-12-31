package com.eric.ecommerce.exceptions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ProductNotFoundException.class)
	public ResponseEntity<ApiError> handleProductNotFound(ProductNotFoundException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("product", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.NOT_FOUND.value(), "Produto não encontrado", map);

		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);

	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleArgumentNotValidException(MethodArgumentNotValidException ex) {

		Map<String, String> map = new HashMap<>();
		List<FieldError> erros = ex.getBindingResult().getFieldErrors();

		for (FieldError erro : erros) {
			map.put(erro.getField(), erro.getDefaultMessage());
		}

		ApiError apiError = new ApiError(HttpStatus.BAD_REQUEST.value(), "Erro de validação", map);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);

	}

	@ExceptionHandler(CategoriaNotFoundException.class)
	public ResponseEntity<ApiError> handleCategoriaNotFoundException(CategoriaNotFoundException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("categoria", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.NOT_FOUND.value(), "Categoria não encontrada", map);

		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);

	}

	@ExceptionHandler(InvalidPriceRangeException.class)
	public ResponseEntity<ApiError> handleInvalidPriceRangeException(InvalidPriceRangeException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("preco", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.BAD_REQUEST.value(), "Faixa de preço inválida", map);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);

	}

	@ExceptionHandler(CategoriaInUseException.class)
	public ResponseEntity<ApiError> handleCategoriaInUseException(CategoriaInUseException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("categoria", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.CONFLICT.value(), "Categoria em uso", map);

		return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);

	}

	@ExceptionHandler(EmailAlreadyExistsException.class)
	public ResponseEntity<ApiError> handleEmailAlreadyExistsException(EmailAlreadyExistsException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("email", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.CONFLICT.value(), "Email já existe", map);

		return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);

	}

	@ExceptionHandler(InvalidCredentialsException.class)
	public ResponseEntity<ApiError> handleInvalidCredentialsException(InvalidCredentialsException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("login", "E=mail ou senha incorretos");

		ApiError apiError = new ApiError(HttpStatus.UNAUTHORIZED.value(), "Credenciais inválidas", map);

		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiError);

	}

	@ExceptionHandler(UserNotFoundException.class)
	public ResponseEntity<ApiError> handleUserNotFoundException(UserNotFoundException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("user", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.NOT_FOUND.value(), "Usuário não encontrado", map);

		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
	}

	@ExceptionHandler(InvalidCartQuantityException.class)
	public ResponseEntity<ApiError> handleInvalidCartQuantityException(InvalidCartQuantityException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("quantidade", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.BAD_REQUEST.value(), "Quantidade inválida", map);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);

	}

	@ExceptionHandler(CartItemNotFoundException.class)
	public ResponseEntity<ApiError> handleCartItemNotFoundException(CartItemNotFoundException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("item", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.NOT_FOUND.value(), "Item não encontrado no carrinho", map);

		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);

	}

	@ExceptionHandler(EmptyCartException.class)
	public ResponseEntity<ApiError> handleEmptyCartException(EmptyCartException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("cart", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.BAD_REQUEST.value(), "Carrinho vazio", map);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);
	}

	@ExceptionHandler(OrderNotFoundException.class)
	public ResponseEntity<ApiError> handleOrderNotFound(OrderNotFoundException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("order", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.NOT_FOUND.value(), "Pedido não encontrado", map);

		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);

	}

	@ExceptionHandler(InvalidOrderStatusTransitionException.class)
	public ResponseEntity<ApiError> handleInvalidOrderStatusTransition(InvalidOrderStatusTransitionException ex) {

		Map<String, String> map = new HashMap<>();
		map.put("status", ex.getMessage());

		ApiError apiError = new ApiError(HttpStatus.CONFLICT.value(), "Transição de status inválida", map);

		return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);

	}

}
