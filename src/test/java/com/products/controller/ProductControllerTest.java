package com.products.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.products.config.SecurityConfig;
import com.products.dto.ProductRequest;
import com.products.exception.GlobalExceptionHandler;
import com.products.model.Product;
import com.products.ratelimit.RateLimitService;
import com.products.service.ProductService;

@WebMvcTest(ProductController.class)
@Import({ SecurityConfig.class, com.products.config.RateLimitConfig.class, RateLimitService.class, GlobalExceptionHandler.class, ProductControllerTest.TestSecurityConfiguration.class })
class ProductControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ProductService productService;

	@Test
	void userCanReadProducts() throws Exception {
		Product product = product("SKU-1", "Headphones");
		when(productService.findAll()).thenReturn(List.of(product));

		mockMvc.perform(get("/api/products")
				.with(httpBasic("user@example.com", "userpass")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].sku").value("SKU-1"));
	}

	@Test
	void regularUserCannotCreateProducts() throws Exception {
		mockMvc.perform(post("/api/products")
				.with(httpBasic("user@example.com", "userpass"))
				.contentType("application/json")
				.content(validProductJson()))
				.andExpect(status().isForbidden());

		verify(productService, org.mockito.Mockito.never()).create(any(ProductRequest.class));
	}

	@Test
	void adminCanCreateProducts() throws Exception {
		when(productService.create(any(ProductRequest.class))).thenReturn(product("SKU-2", "Mouse"));

		mockMvc.perform(post("/api/products")
				.with(httpBasic("admin@example.com", "adminpass"))
				.contentType("application/json")
				.content(validProductJson()))
				.andExpect(status().isCreated());

		verify(productService).create(any(ProductRequest.class));
	}

	@Test
	void invalidProductRequestReturnsFieldErrors() throws Exception {
		mockMvc.perform(post("/api/products")
				.with(httpBasic("admin@example.com", "adminpass"))
				.contentType("application/json")
				.content("{\"sku\":\"\",\"name\":\"\",\"price\":-1,\"active\":true}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Request validation failed"))
				.andExpect(jsonPath("$.fieldErrors.sku").exists())
				.andExpect(jsonPath("$.fieldErrors.name").exists())
				.andExpect(jsonPath("$.fieldErrors.price").exists());

		verify(productService, org.mockito.Mockito.never()).create(any(ProductRequest.class));
	}

	private static Product product(String sku, String name) {
		Product product = new Product();
		product.setSku(sku);
		product.setName(name);
		product.setPrice(BigDecimal.TEN);
		product.setActive(true);
		return product;
	}

	private static String validProductJson() {
		return "{\"sku\":\"SKU-1\",\"name\":\"Headphones\",\"description\":\"Test\",\"price\":99.99,\"active\":true}";
	}

	@TestConfiguration
	static class TestSecurityConfiguration {

		@Bean
		UserDetailsService userDetailsService() {
			return new InMemoryUserDetailsManager(
					User.withUsername("user@example.com").password("{noop}userpass").roles("USER").build(),
					User.withUsername("admin@example.com").password("{noop}adminpass").roles("ADMIN").build());
		}
	}
}
