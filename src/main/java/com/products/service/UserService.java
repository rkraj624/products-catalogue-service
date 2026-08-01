package com.products.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.products.dto.UserRegistrationRequest;
import com.products.dto.UserRoleUpdateRequest;
import com.products.dto.UserUpdateRequest;
import com.products.model.Role;
import com.products.model.User;
import com.products.repository.UserRepository;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public List<User> findAll() {
		return userRepository.findAll();
	}

	@Transactional(readOnly = true)
	public Optional<User> findById(UUID id) {
		return userRepository.findById(id);
	}

	@Transactional
	public User register(UserRegistrationRequest request) {
		User user = new User();
		user.setName(request.name());
		user.setEmail(request.email());
		user.setPassword(passwordEncoder.encode(request.password()));
		user.setRole(resolveRegistrationRole(request.role()));
		return userRepository.save(user);
	}

	private Role resolveRegistrationRole(Role requestedRole) {
		if (requestedRole != Role.ADMIN) {
			return Role.USER;
		}

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		boolean currentUserIsAdmin = authentication != null
				&& authentication.getAuthorities().stream()
						.anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
		return currentUserIsAdmin ? Role.ADMIN : Role.USER;
	}

	@Transactional
	public Optional<User> update(UUID id, UserUpdateRequest request) {
		return userRepository.findById(id)
				.map(existingUser -> {
					existingUser.setName(request.name());
					existingUser.setEmail(request.email());
					return userRepository.save(existingUser);
				});
	}

	@Transactional
	public Optional<User> updateRole(UUID id, UserRoleUpdateRequest request) {
		return userRepository.findById(id)
				.map(existingUser -> {
					existingUser.setRole(request.role());
					return userRepository.save(existingUser);
				});
	}

	@Transactional
	public void createInitialAdmin(String email, String password) {
		if (userRepository.findByEmail(email).isPresent()) {
			return;
		}

		User admin = new User();
		admin.setName("Initial Administrator");
		admin.setEmail(email);
		admin.setPassword(passwordEncoder.encode(password));
		admin.setRole(Role.ADMIN);
		userRepository.save(admin);
	}

	@Transactional
	public boolean delete(UUID id) {
		if (!userRepository.existsById(id)) {
			return false;
		}

		userRepository.deleteById(id);
		return true;
	}
}
