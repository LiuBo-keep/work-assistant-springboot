package com.work.assistant.common.security;

import com.work.assistant.common.constant.CryptoConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;

/**
 * 登录令牌工具（基于标准 JWT）。
 *
 * <p>使用 jjwt 签发/校验标准 JWT，格式为 {@code Header.Payload.Signature} 三段式，
 * 签名算法 HS256（HMAC-SHA256）。与手写令牌相比，具备标准化的过期时间（{@code exp}）、
 * 签发时间（{@code iat}）声明，便于前端解析与跨系统互通。
 *
 * <p>载荷声明：
 * <ul>
 *   <li>{@code sub}：用户名（subject 标准声明）；</li>
 *   <li>{@code role}：用户角色（自定义声明，供目录级权限控制）；</li>
 *   <li>{@code iat} / {@code exp}：签发时间与过期时间（标准声明）。</li>
 * </ul>
 *
 * <p>签名密钥由系统内 {@link CryptoConstants#SERVER_SECRET} 派生，保证令牌与服务端绑定；
 * 令牌过期时间 {@link #TOKEN_TTL} 控制有效期，防止长期复用。
 *
 * @author aidan.liu
 */
public final class TokenUtils {

  /**
   * 令牌有效期。
   */
  public static final Duration TOKEN_TTL = Duration.ofHours(12);

  /**
   * 角色自定义声明的键名。
   */
  private static final String CLAIM_ROLE = "role";

  /**
   * HS256 签名密钥（由系统密钥派生，长度需满足 HS256 最低 256-bit）。
   */
  private static final SecretKey SIGNING_KEY =
      Keys.hmacShaKeyFor(CryptoConstants.SERVER_SECRET.getBytes(StandardCharsets.UTF_8));

  private TokenUtils() {
  }

  /**
   * 签发 JWT 令牌。
   *
   * @param userName 用户名（写入 {@code sub}）
   * @param role     用户角色（写入 {@code role} 声明）
   * @return JWT 令牌字符串
   */
  public static String issueToken(String userName, String role) {
    Date now = new Date();
    Date expireAt = new Date(now.getTime() + TOKEN_TTL.toMillis());
    return Jwts.builder()
        .subject(userName)
        .claim(CLAIM_ROLE, role == null ? "" : role)
        .issuedAt(now)
        .expiration(expireAt)
        .signWith(SIGNING_KEY)
        .compact();
  }

  /**
   * 校验并解析令牌，返回令牌携带的用户信息。
   *
   * @param token JWT 令牌
   * @return 解析出的用户信息（含用户名与角色）；无效、签名不匹配或过期返回 {@code null}
   */
  public static TokenInfo verify(String token) {
    if (token == null || token.isEmpty()) {
      return null;
    }
    try {
      Claims claims = Jwts.parser()
          .verifyWith(SIGNING_KEY)
          .build()
          .parseSignedClaims(token)
          .getPayload();

      TokenInfo info = new TokenInfo();
      info.userName = claims.getSubject();
      info.role = claims.get(CLAIM_ROLE, String.class);
      return info;
    } catch (JwtException | IllegalArgumentException e) {
      // 签名校验失败、令牌格式非法或已过期等，统一视为无效令牌。
      return null;
    }
  }

  /**
   * 校验并解析令牌，仅返回用户名。
   *
   * @param token JWT 令牌
   * @return 解析出的用户名；无效或过期返回 {@code null}
   */
  public static String verifyAndGetUserName(String token) {
    TokenInfo info = verify(token);
    return info == null ? null : info.userName;
  }

  /**
   * 令牌解析结果（用户名 + 角色）。
   */
  public static class TokenInfo {
    private String userName;
    private String role;

    public String getUserName() {
      return userName;
    }

    public String getRole() {
      return role;
    }
  }
}
