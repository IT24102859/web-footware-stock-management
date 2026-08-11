package com.example.webfootware.security;

import com.example.webfootware.entity.*;import com.example.webfootware.repository.UserRepository;import com.example.webfootware.service.AuditService;import jakarta.servlet.ServletException;import jakarta.servlet.http.*;import lombok.RequiredArgsConstructor;import org.springframework.beans.factory.annotation.Value;import org.springframework.security.core.*;import org.springframework.security.web.authentication.*;import org.springframework.stereotype.Component;import org.springframework.transaction.annotation.Transactional;import java.io.IOException;import java.time.LocalDateTime;

@Component @RequiredArgsConstructor
public class AuthenticationAuditHandler implements AuthenticationSuccessHandler,AuthenticationFailureHandler {
 private final UserRepository users;private final AuditService audit;
 @Value("${app.security.max-failed-attempts:5}")private int maxAttempts;
 @Value("${app.security.lock-minutes:15}")private long lockMinutes;
 @Override @Transactional public void onAuthenticationSuccess(HttpServletRequest request,HttpServletResponse response,Authentication authentication)throws IOException{users.findByUsername(authentication.getName()).ifPresent(user->{user.setFailedLoginAttempts(0);user.setLockedUntil(null);user.setAccountNonLocked(true);user.setLastLogin(LocalDateTime.now());users.save(user);});audit.success(AuditAction.LOGIN,AuditModule.AUTH,authentication.getName(),"User login successful",request);response.sendRedirect(request.getContextPath()+"/dashboard");}
 @Override @Transactional public void onAuthenticationFailure(HttpServletRequest request,HttpServletResponse response,AuthenticationException exception)throws IOException,ServletException{String username=request.getParameter("username");users.findByUsername(username==null?"":username).ifPresent(user->{int attempts=user.getFailedLoginAttempts()+1;user.setFailedLoginAttempts(attempts);if(attempts>=maxAttempts)user.setLockedUntil(LocalDateTime.now().plusMinutes(lockMinutes));users.save(user);});audit.failure(AuditAction.LOGIN_FAILED,AuditModule.AUTH,username,"Authentication attempt failed","Invalid credentials or unavailable account",request);response.sendRedirect(request.getContextPath()+"/login?error=true");}
}
