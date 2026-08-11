package com.example.webfootware.repository;
import com.example.webfootware.entity.*;import org.springframework.data.domain.*;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;import java.time.LocalDateTime;
public interface AuditLogRepository extends JpaRepository<AuditLog,Long>{
 @Query("select a from AuditLog a where (:q is null or lower(coalesce(a.username,'')) like lower(concat('%',:q,'%')) or lower(coalesce(a.description,'')) like lower(concat('%',:q,'%')) or lower(coalesce(a.entityReference,'')) like lower(concat('%',:q,'%'))) and (:module is null or a.module=:module) and (:action is null or a.actionType=:action) and (:success is null or a.success=:success) and (:from is null or a.createdAt>=:from) and (:to is null or a.createdAt<:to)")
 Page<AuditLog> search(@Param("q")String q,@Param("module")AuditModule module,@Param("action")AuditAction action,@Param("success")Boolean success,@Param("from")LocalDateTime from,@Param("to")LocalDateTime to,Pageable pageable);
}
