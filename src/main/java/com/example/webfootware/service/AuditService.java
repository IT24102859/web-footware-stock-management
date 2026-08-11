package com.example.webfootware.service;

import com.example.webfootware.entity.*;import com.example.webfootware.repository.AuditLogRepository;import jakarta.servlet.http.HttpServletRequest;import lombok.RequiredArgsConstructor;import org.springframework.security.core.*;import org.springframework.security.core.context.SecurityContextHolder;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.*;

@Service @RequiredArgsConstructor
public class AuditService {
 private final AuditLogRepository repository;
 @Transactional(propagation=Propagation.REQUIRES_NEW,noRollbackFor=Exception.class)
 public void log(AuditAction action,AuditModule module,String entityType,String entityId,String reference,String description,String oldValue,String newValue,boolean success,String failure,HttpServletRequest request){
  try{AuditLog log=new AuditLog();Authentication auth=SecurityContextHolder.getContext().getAuthentication();if(auth!=null&&auth.isAuthenticated()&&!"anonymousUser".equals(auth.getName())){log.setUsername(limit(auth.getName(),100));if(auth.getPrincipal() instanceof User u){log.setUserId(u.getId());log.setUserRole(u.getRole()==null?null:limit(u.getRole().getName(),80));}}
   if(log.getUsername()==null&&module==AuditModule.AUTH)log.setUsername(limit(reference,100));log.setActionType(action);log.setModule(module);log.setEntityType(limit(entityType,100));log.setEntityId(limit(entityId,100));log.setEntityReference(limit(reference,160));log.setDescription(limit(description,1000));log.setOldValue(safe(oldValue,2000));log.setNewValue(safe(newValue,2000));log.setSuccess(success);log.setFailureReason(safe(failure,500));if(request!=null){log.setIpAddress(limit(clientIp(request),64));log.setUserAgent(limit(request.getHeader("User-Agent"),500));log.setRequestMethod(limit(request.getMethod(),12));log.setRequestPath(limit(request.getRequestURI(),500));}repository.save(log);
  }catch(RuntimeException ignored){}
 }
 public void success(AuditAction a,AuditModule m,String ref,String description,HttpServletRequest r){log(a,m,null,null,ref,description,null,null,true,null,r);}
 public void failure(AuditAction a,AuditModule m,String ref,String description,String reason,HttpServletRequest r){log(a,m,null,null,ref,description,null,null,false,reason,r);}
 private String safe(String value,int max){if(value==null)return null;String clean=value.replaceAll("(?i)(password|token|secret|cvv)\\s*[:=]\\s*[^,;\\s]+","$1=[REDACTED]");return limit(clean,max);}
 private String limit(String value,int max){return value==null?null:value.substring(0,Math.min(value.length(),max));}
 private String clientIp(HttpServletRequest r){String forwarded=r.getHeader("X-Forwarded-For");return forwarded==null||forwarded.isBlank()?r.getRemoteAddr():forwarded.split(",")[0].trim();}
}
