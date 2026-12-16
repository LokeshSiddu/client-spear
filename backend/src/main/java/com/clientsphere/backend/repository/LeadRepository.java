package com.clientsphere.backend.repository;

import com.clientsphere.backend.entity.Lead;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeadRepository
        extends JpaRepository<Lead, Long> {

    List<Lead> findByOwnerIdOrderByCreatedAtDesc(
            Long ownerId);

    Optional<Lead> findByIdAndOwnerId(
            Long id, Long ownerId);

    List<Lead> findByOwnerIdAndStatus(
            Long ownerId, String status);

    List<Lead> findByOwnerIdAndPriority(
            Long ownerId, String priority);

    List<Lead> findByOwnerIdAndFullNameContainingIgnoreCase(
            Long ownerId, String fullName);

    long countByOwnerId(Long ownerId);

    long countByOwnerIdAndStatus(
            Long ownerId, String status);

    long countByOwnerIdAndPriority(
            Long ownerId, String priority);
}