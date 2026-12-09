package com.shoestore.repository;

import com.shoestore.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsernameAndIsDeletedFalse(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    List<User> findAllByIsDeletedFalseOrderByCreatedAtDesc();
    long countByIsDeletedFalse();
}
