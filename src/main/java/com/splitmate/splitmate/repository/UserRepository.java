package com.splitmate.splitmate.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.splitmate.splitmate.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
	Optional<User> findByEmailIgnoreCase(String email);
	Optional<User> findFirstByOrderByIdAsc();
	boolean existsByEmailIgnoreCase(String email);
}
