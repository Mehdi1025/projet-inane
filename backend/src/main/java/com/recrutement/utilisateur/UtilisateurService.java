package com.recrutement.utilisateur;

import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.utilisateur.dto.ActivationRequest;
import com.recrutement.utilisateur.dto.ChangerRoleRequest;
import com.recrutement.utilisateur.dto.CreerUtilisateurRequest;
import com.recrutement.utilisateur.dto.UtilisateurResponse;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UtilisateurService {

	private final UtilisateurRepository utilisateurRepository;
	private final PasswordEncoder passwordEncoder;

	@Transactional(readOnly = true)
	public List<UtilisateurResponse> lister() {
		return utilisateurRepository.findAll().stream()
				.map(UtilisateurResponse::depuis)
				.toList();
	}

	@Transactional
	public UtilisateurResponse creer(CreerUtilisateurRequest request) {
		if (request.role() == Role.CANDIDAT) {
			throw new ForbiddenActionException("Les candidats s'inscrivent via /api/auth/inscription.");
		}
		String email = request.email().trim().toLowerCase();
		if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
			throw new ConflictException("Un compte existe déjà avec cet e-mail.");
		}
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setEmail(email);
		utilisateur.setMotDePasseHash(passwordEncoder.encode(request.motDePasse()));
		utilisateur.setPrenom(request.prenom());
		utilisateur.setNom(request.nom());
		utilisateur.setTelephone(request.telephone());
		utilisateur.setRole(request.role());
		utilisateur.setActif(true);
		utilisateurRepository.save(utilisateur);
		return UtilisateurResponse.depuis(utilisateur);
	}

	@Transactional
	public UtilisateurResponse changerRole(UUID id, ChangerRoleRequest request) {
		if (request.role() == Role.CANDIDAT) {
			throw new ForbiddenActionException("Le rôle CANDIDAT n'est pas attribuable par ce flux.");
		}
		Utilisateur utilisateur = utilisateurParId(id);
		utilisateur.setRole(request.role());
		return UtilisateurResponse.depuis(utilisateur);
	}

	@Transactional
	public UtilisateurResponse changerActivation(UUID id, ActivationRequest request) {
		Utilisateur utilisateur = utilisateurParId(id);
		utilisateur.setActif(request.actif());
		return UtilisateurResponse.depuis(utilisateur);
	}

	private Utilisateur utilisateurParId(UUID id) {
		return utilisateurRepository.findById(id).orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
	}

}