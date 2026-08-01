package com.goungue.backend.controller;

import org.springframework.data.domain.PageRequest;
import jakarta.servlet.http.HttpServletRequest;
import com.goungue.backend.dto.EvenementRequestDTO;
import com.goungue.backend.model.Evenement;
import com.goungue.backend.repository.EvenementRepository;
import com.goungue.backend.service.AuthorizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evenements")
@RequiredArgsConstructor
public class EvenementController {

    private final EvenementRepository evenementRepository;
    private final AuthorizationService authorizationService;

    // GET /api/evenements -> liste publique (actifs uniquement, triés par date)
    @GetMapping
    public List<Evenement> listeActifs() {
        return evenementRepository.findByActifTrueOrderByDateEvenementAsc();
    }

    // GET /api/evenements/admin -> liste complète (admin uniquement)
    @GetMapping("/admin")
    public ResponseEntity<?> listeComplete(HttpServletRequest request) {
        authorizationService.requireAdmin(request);
        return ResponseEntity.ok(evenementRepository.findAll(PageRequest.of(0, 500)).getContent());
    }

    // POST /api/evenements -> créer (admin uniquement)
    @PostMapping
    public ResponseEntity<?> creer(HttpServletRequest request, @Valid @RequestBody EvenementRequestDTO dto) {
        authorizationService.requireAdmin(request);

        Evenement evenement = new Evenement();
        evenement.setTitre(dto.getTitre());
        evenement.setDescription(dto.getDescription());
        evenement.setDateEvenement(dto.getDateEvenement());
        evenement.setLieu(dto.getLieu());
        evenement.setActif(dto.isActif());

        Evenement saved = evenementRepository.save(evenement);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // PUT /api/evenements/{id} -> modifier (admin uniquement)
    @PutMapping("/{id}")
    public ResponseEntity<?> modifier(HttpServletRequest request, @PathVariable Long id, @Valid @RequestBody EvenementRequestDTO dto) {
        authorizationService.requireAdmin(request);

        return evenementRepository.findById(id)
                .map(e -> {
                    e.setTitre(dto.getTitre());
                    e.setDescription(dto.getDescription());
                    e.setDateEvenement(dto.getDateEvenement());
                    e.setLieu(dto.getLieu());
                    e.setActif(dto.isActif());
                    return ResponseEntity.ok(evenementRepository.save(e));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE /api/evenements/{id} -> supprimer (admin uniquement)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> supprimer(HttpServletRequest request, @PathVariable Long id) {
        authorizationService.requireAdmin(request);

        if (!evenementRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        evenementRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
