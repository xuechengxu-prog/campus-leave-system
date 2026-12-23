package com.example.campusleave.util;

import com.example.campusleave.common.ResultCode;
import com.example.campusleave.config.SecurityConfig;
import com.example.campusleave.dto.response.UserDetailResponseDTO;
import com.example.campusleave.enumclass.UserStatus;
import com.example.campusleave.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Resource
    private UserService userService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String requestUrl = request.getRequestURI();
        return SecurityConfig.isPublicPaths(requestUrl);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String token = JwtTokenUtil.extractTokenFromRequest(request);

        if (StringUtils.hasText(token)) {
            JwtTokenUtil.TokenVerificationResult verificationResult = JwtTokenUtil.validateToken(token);
            if (verificationResult != null && verificationResult.isValid()) {
                UserDetailResponseDTO user = userService.getUserById(verificationResult.getUserId());
                if (user != null && UserStatus.NORMAL.getCode().equals(user.getStatus())) {
                    List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                            new SimpleGrantedAuthority(user.getRole())
                    );
                    UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                            user.getUsername(), null, authorities
                    );
                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                    request.setAttribute("jwtToken", token);
                } else {
                    SecurityContextHolder.clearContext();
                    ResponseUtil.writeError(response, ResultCode.TOKEN_ACCESS_FORBIDDEN);
                    return;
                }
            } else {
                SecurityContextHolder.clearContext();
                ResponseUtil.writeError(response, ResultCode.TOKEN_INVALID);
                return;
            }
        } else {
            SecurityContextHolder.clearContext();
            ResponseUtil.writeError(response, ResultCode.UNAUTHORIZED);
            return;
        }

        chain.doFilter(request, response);
    }
}
