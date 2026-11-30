package com.example.eacess.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.eacess.model.Frete;

/**
 * Acesso aos fretes gravados (UC05).
 */
public interface FreteRepository extends JpaRepository<Frete, Integer> {
}
