package com.kemaless.core.repository;

import com.kemaless.core.model.AccessPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AccessPolicyRepository extends JpaRepository<AccessPolicy, UUID> {

}
