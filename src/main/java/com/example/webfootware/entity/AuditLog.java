package com.example.webfootware.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name="audit_logs",indexes={@Index(name="ix_audit_created",columnList="created_at"),@Index(name="ix_audit_user",columnList="username"),@Index(name="ix_audit_module_action",columnList="module,action_type")})
@Getter @Setter @NoArgsConstructor
public class AuditLog {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long userId;
 @Column(length=100) private String username;
 @Column(length=80) private String userRole;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=40) private AuditAction actionType;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private AuditModule module;
 @Column(length=100) private String entityType;
 @Column(length=100) private String entityId;
 @Column(length=160) private String entityReference;
 @Column(length=1000) private String description;
 @Column(length=2000) private String oldValue;
 @Column(length=2000) private String newValue;
 @Column(length=64) private String ipAddress;
 @Column(length=500) private String userAgent;
 @Column(length=12) private String requestMethod;
 @Column(length=500) private String requestPath;
 @Column(nullable=false) private boolean success;
 @Column(length=500) private String failureReason;
 @Column(name="created_at",nullable=false,updatable=false) private LocalDateTime createdAt;
 @PrePersist void created(){if(createdAt==null)createdAt=LocalDateTime.now();}
}
