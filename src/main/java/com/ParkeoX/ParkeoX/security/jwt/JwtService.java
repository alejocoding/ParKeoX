package com.ParkeoX.ParkeoX.security.jwt;

import com.ParkeoX.ParkeoX.models.Company;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class JwtService {
    private final String SECRET_KEY = "bXlfc2VjcmV0X2tleV8xMjM0NTY3ODkwMTIzNDU2Nzg5MA==";

    /** Nombre del claim con el identificador de sesión (ver Users.sessionId). */
    public static final String CLAIM_SESION = "sid";

    public String generateToken(String nombre, String email, String rol, String estado, String company,
                                java.util.Collection<String> permisos, String sessionId) {
        return Jwts.builder()
                .setSubject(email)
                .claim(CLAIM_SESION, sessionId)
                .claim("nombre", nombre)
                .claim("rol", rol)
                .claim("estado", estado)
                .claim("company", company)
                .claim("permisos", permisos)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60))
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                .compact();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return extractAllClaims(token).get("rol", String.class);
    }

    /** null en tokens emitidos antes de existir la sesión única. */
    public String extractSessionId(String token) {
        return extractAllClaims(token).get(CLAIM_SESION, String.class);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .setSigningKey(SECRET_KEY)
                .parseClaimsJws(token)
                .getBody();
    }
}
