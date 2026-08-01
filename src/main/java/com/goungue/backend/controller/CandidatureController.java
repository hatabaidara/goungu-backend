package com.goungue.backend.controller;

import org.springframework.data.domain.PageRequest;
import jakarta.servlet.http.HttpServletRequest;
import com.goungue.backend.dto.CandidatureRequestDTO;
import com.goungue.backend.model.Candidature;
import com.goungue.backend.repository.CandidatureRepository;
import com.goungue.backend.service.AuthorizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidatures")
@RequiredArgsConstructor
public class CandidatureController {

    private final CandidatureRepository candidatureRepository;
    private final AuthorizationService authorizationService;

    // POST /api/candidatures -> créer une candidature (public, depuis le formulaire)
    @PostMapping
    public ResponseEntity<Candidature> creer(@Valid @RequestBody CandidatureRequestDTO dto) {
        Candidature candidature = new Candidature();
        candidature.setName(dto.getName());
        candidature.setEmail(dto.getEmail());
        candidature.setPhone(dto.getPhone());
        candidature.setProgramme(dto.getProgramme());
        candidature.setMotivation(dto.getMotivation());

        Candidature saved = candidatureRepository.save(candidature);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // GET /api/candidatures -> liste toutes les candidatures (admin uniquement)
    @GetMapping
    public ResponseEntity<?> liste(HttpServletRequest request) {
        authorizationService.requireAdmin(request);
        return ResponseEntity.ok(candidatureRepository.findAll(PageRequest.of(0, 500)).getContent());
    }

    // GET /api/candidatures/{id} -> détail d'une candidature (admin uniquement)
    @GetMapping("/{id}")
    public ResponseEntity<?> detail(HttpServletRequest request, @PathVariable Long id) {
        authorizationService.requireAdmin(request);
        return candidatureRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // PUT /api/candidatures/{id}/statut -> changer le statut (admin uniquement)
    @PutMapping("/{id}/statut")
    public ResponseEntity<?> changerStatut(HttpServletRequest request, @PathVariable Long id, @RequestParam String statut) {
        authorizationService.requireAdmin(request);

        List<String> statutsValides = List.of("EN_ATTENTE", "ACCEPTEE", "REFUSEE");
        if (!statutsValides.contains(statut)) {
            return ResponseEntity.badRequest().body("Statut invalide");
        }

        return candidatureRepository.findById(id)
                .map(c -> {
                    c.setStatut(statut);
                    return ResponseEntity.ok(candidatureRepository.save(c));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
