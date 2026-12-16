
package com.clientsphere.backend.repository;

import com.clientsphere.backend.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository
        extends JpaRepository<Customer, Long> {

    List<Customer> findByOwnerIdOrderByCreatedAtDesc(
            Long ownerId);

    Optional<Customer> findByIdAndOwnerId(
            Long id, Long ownerId);

    List<Customer> findByOwnerIdAndFullNameContainingIgnoreCase(
            Long ownerId, String fullName);

    List<Customer> findByOwnerIdAndEmailContainingIgnoreCase(
            Long ownerId, String email);

    List<Customer> findByOwnerIdAndStatus(
            Long ownerId, String status);
    
    List<Customer> findByOwnerIdAndEmailIgnoreCase(
    	    Long ownerId,
    	    String email
    	);

    long countByOwnerId(Long ownerId);

    long countByOwnerIdAndStatus(
            Long ownerId, String status);
    boolean existsByOwnerIdAndEmailIgnoreCase(
    	    Long ownerId,
    	    String email
    	);

    	boolean existsByOwnerIdAndPhone(
    	    Long ownerId,
    	    String phone
    	);
}

