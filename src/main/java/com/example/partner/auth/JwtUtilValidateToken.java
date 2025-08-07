package com.example.partner.auth;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class JwtUtilValidateToken {

    private static final Logger logger = LoggerFactory.getLogger(JwtUtilValidateToken.class);

    @Value("${jwt.secret}")
    private String secret; //Titkos kulcs a JWT aláíráshoz, application.properties-ből

    // Titkos kulcs generálása a secret-ből
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
    /**
     * JWT token validálása.
     * @param token A bejövő JWT token (Authorization headerből, Bearer előtag nélkül).
     * @return true, ha valid; false, ha nem.
     */

    public boolean validateToken(String token) {
        try {
            //Parse-oljuk a tokent, ellenőrizzük az aláírást
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            // Ellenőrizzuk hogy a token a Tickettől jön e
            String issuer = claims.getIssuer();
            if (!issuer.equals("TICKET")) {
                logger.warn("Invalid issuer: {}", issuer);
                return false;
            }

            // Ellenőrizzük hogy nem járt-e le
            if (claims.getExpiration() != null && claims.getExpiration().before(new java.util.Date())) {
                logger.warn("TOKEN EXPIRED:");
                return false;
            }

            logger.debug("Valid JWT token received: {}", issuer);
            return true;
        } catch (JwtException e) {
            logger.error("Invalid JWT token: {}", e.getMessage());
            return false;
        } catch (IllegalArgumentException e) {
            logger.error("JWT claims string is empty: {}", e.getMessage());
            return false;
        }
    }
}
