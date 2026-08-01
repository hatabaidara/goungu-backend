package com.goungue.backend.repository;

import com.goungue.backend.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByEmail(String email);
    Optional<Utilisateur> findByResetToken(String resetToken);
    List<Utilisateur> findByRole(String role);
    List<Utilisateur> findByParentId(Long parentId);
    List<Utilisateur> findByMentorId(Long mentorId);
}
