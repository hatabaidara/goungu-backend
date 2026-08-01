package com.goungue.backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import com.goungue.backend.model.PasseportEntree;
import com.goungue.backend.model.Utilisateur;
import com.goungue.backend.repository.PasseportEntreeRepository;
import com.goungue.backend.service.AuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/passeport")
@RequiredArgsConstructor
public class PasseportController {

    private final PasseportEntreeRepository passeportEntreeRepository;
    private final AuthorizationService authorizationService;

    // GET /api/passeport/mon-passeport -> toutes les entrées du jeune connecté
    @GetMapping("/mon-passeport")
    public ResponseEntity<?> monPasseport(HttpServletRequest request) {
        Utilisateur jeune = authorizationService.requireUtilisateur(request);
        List<PasseportEntree> entrees = passeportEntreeRepository.findByJeuneIdOrderByCreatedAtAsc(jeune.getId());
        return ResponseEntity.ok(entrees);
    }

    // POST /api/passeport -> ajouter une entrée (body: {type, titre, description})
    @PostMapping
    public ResponseEntity<?> ajouter(HttpServletRequest request, @RequestBody Map<String, String> body) {
        Utilisateur jeune = authorizationService.requireUtilisateur(request);

        String type = body.get("type");
        String titre = body.get("titre");
        String description = body.get("description");

        if (!"COMPETENCE".equals(type) && !"REALISATION".equals(type)) {
            return ResponseEntity.badRequest().body("Type invalide");
        }
        if (titre == null || titre.isBlank()) {
            return ResponseEntity.badRequest().body("Le titre est obligatoire");
        }

        PasseportEntree entree = new PasseportEntree();
        entree.setJeuneId(jeune.getId());
        entree.setType(type);
        entree.setTitre(titre);
        entree.setDescription(description);

        PasseportEntree saved = passeportEntreeRepository.save(entree);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // DELETE /api/passeport/{id} -> supprimer une entrée (uniquement la sienne)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> supprimer(HttpServletRequest request, @PathVariable Long id) {
        Utilisateur jeune = authorizationService.requireUtilisateur(request);

        PasseportEntree entree = passeportEntreeRepository.findById(id).orElse(null);
        if (entree == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrée non trouvée");
        }
        if (!entree.getJeuneId().equals(jeune.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Cette entrée ne vous appartient pas");
        }

        passeportEntreeRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Entrée supprimée"));
    }
}
