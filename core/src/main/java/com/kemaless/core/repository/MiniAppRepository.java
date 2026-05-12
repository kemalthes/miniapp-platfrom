package com.kemaless.core.repository;

import com.kemaless.core.model.MiniApp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface MiniAppRepository extends JpaRepository<MiniApp, UUID> {

    boolean existsByCode(String code);
}
