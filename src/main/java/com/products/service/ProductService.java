package com.products.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.products.dto.ProductRequest;
import com.products.model.Product;
import com.products.repository.ProductRepository;

@Service
public class ProductService {

	private final ProductRepository productRepository;

	public ProductService(ProductRepository productRepository) {
		this.productRepository = productRepository;
	}

	@Transactional(readOnly = true)
	public List<Product> findAll() {
		return productRepository.findAll();
	}

	@Transactional(readOnly = true)
	public Optional<Product> findById(UUID id) {
		return productRepository.findById(id);
	}

	@Transactional
	public Product create(ProductRequest request) {
		Product product = new Product();
		apply(request, product);
		return productRepository.save(product);
	}

	@Transactional
	public Optional<Product> update(UUID id, ProductRequest request) {
		return productRepository.findById(id)
				.map(product -> {
					apply(request, product);
					return productRepository.save(product);
				});
	}

	@Transactional
	public boolean delete(UUID id) {
		if (!productRepository.existsById(id)) {
			return false;
		}

		productRepository.deleteById(id);
		return true;
	}

	private void apply(ProductRequest request, Product product) {
		product.setSku(request.sku());
		product.setName(request.name());
		product.setDescription(request.description());
		product.setPrice(request.price());
		product.setActive(request.active());
	}
}
