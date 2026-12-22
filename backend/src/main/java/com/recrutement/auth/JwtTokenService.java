package com.recrutement.auth;

import com.recrutement.utilisateur.Utilisateur;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtTokenService {

	private final JwtEncoder jwtEncoder;

	@Value("${app.jwt.expiration-minutes}")
	private long expirationMinutes;

	public String generer(Utilisateur utilisateur) {
		Instant maintenant = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("recrutement-api")
				.issuedAt(maintenant)
				.expiresAt(maintenant.plus(expirationMinutes, ChronoUnit.MINUTES))
				.subject(utilisateur.getId().toString())
				.claim("email", utilisateur.getEmail())
				.claim("role", utilisateur.getRole().name())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

}