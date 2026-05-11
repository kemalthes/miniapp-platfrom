package com.kemaless.core.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "host_apps")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostApp {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(name = "client_id", nullable = false, unique = true)
    private String clientId;

    @Column(name = "client_secret_hash", nullable = false)
    private String clientSecretHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HostStatus status;

    @Column(name = "allowed_origins", columnDefinition = "jsonb")
    private List<String> allowedOrigins;

    @Column(name = "allowed_redirect_urls", columnDefinition = "jsonb")
    private List<String> allowedRedirectUrls;

    @Column(name = "allowed_package_names", columnDefinition = "jsonb")
    private List<String> allowedPackageNames;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
