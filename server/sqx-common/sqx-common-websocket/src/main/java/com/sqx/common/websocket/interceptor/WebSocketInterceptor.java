package com.sqx.common.websocket.interceptor;

import com.sqx.common.core.exception.SqxException;
import com.sqx.common.core.utils.SpringContextHolder;
import com.sqx.common.shiro.utils.JwtUtil;
import com.sqx.common.websocket.constants.WebSocketConstants;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import javax.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Map;

/**
 * WebSocket 握手拦截：从 URL / Header 取 token，用 JWT subject 绑定用户。
 */
@Slf4j
public class WebSocketInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        String userId = resolveUserId(request);
        if (StringUtils.isBlank(userId)) {
            log.error("[websocket] - 无法解析用户ID, 拒绝连接");
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        attributes.put(WebSocketConstants.LOGIN_KEY, userId);
        return true;
    }

    private String resolveUserId(ServerHttpRequest request) {
        JwtUtil jwtUtil = SpringContextHolder.getBean(JwtUtil.class);
        String headerName = jwtUtil.getHeader();
        String token = extractToken(request, headerName);
        if (StringUtils.isBlank(token)) {
            log.error("[websocket] - token为空, 拒绝连接");
            throw new SqxException(headerName + "不能为空", HttpStatus.UNAUTHORIZED.value());
        }

        Claims claims = jwtUtil.getClaimByToken(token);
        if (claims == null || jwtUtil.isTokenExpired(claims.getExpiration())) {
            log.error("[websocket] - token已失效, 请重新登录");
            throw new SqxException(headerName + "失效，请重新登录", HttpStatus.UNAUTHORIZED.value());
        }

        // JwtUtil.generateToken 把 userId 写在标准 sub 上，兼容旧包里的 subject 自定义 claim
        String subject = claims.getSubject();
        if (StringUtils.isBlank(subject)) {
            Object custom = claims.get("subject");
            if (custom != null) {
                subject = String.valueOf(custom);
            }
        }
        if (StringUtils.isBlank(subject) || "null".equalsIgnoreCase(subject)) {
            return null;
        }
        return subject;
    }

    private String extractToken(ServerHttpRequest request, String headerName) {
        if (request instanceof ServletServerHttpRequest) {
            HttpServletRequest servletRequest = ((ServletServerHttpRequest) request).getServletRequest();
            String token = servletRequest.getHeader(headerName);
            if (StringUtils.isBlank(token)) {
                token = servletRequest.getParameter(headerName);
            }
            if (StringUtils.isBlank(token)) {
                token = servletRequest.getParameter("token");
            }
            if (StringUtils.isNotBlank(token)) {
                return token;
            }
        }

        URI uri = request.getURI();
        if (uri == null || StringUtils.isBlank(uri.getQuery())) {
            return null;
        }
        for (String pair : uri.getQuery().split("&")) {
            int idx = pair.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            String key = pair.substring(0, idx);
            String value = pair.substring(idx + 1);
            if (headerName.equals(key) || "token".equals(key)) {
                return value;
            }
        }
        return null;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {
        log.info("[websocket] - [握手完成]");
    }
}
