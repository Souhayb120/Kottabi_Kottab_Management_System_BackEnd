package com.example.kottabi.repositories;

import com.example.kottabi.enums.Role;
import com.example.kottabi.models.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
	Optional<UserEntity> findByUsername(String username);

	Optional<UserEntity> findByEmail(String email);

	boolean existsByRole(Role role);
}
