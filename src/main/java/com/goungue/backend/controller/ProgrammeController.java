package com.goungue.backend.controller;

import org.springframework.data.domain.PageRequest;
import jakarta.servlet.http.HttpServletRequest;
import com.goungue.backend.dto.ProgrammeRequestDTO;
import com.goungue.backend.model.Programme;
import com.goungue.backend.repository.ProgrammeRepository;
import com.goungue.backend.service.AuthorizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/programmes")
@RequiredArgsConstructor
public class ProgrammeController {

    private final ProgrammeRepository programmeRepository;
    private final AuthorizationService authorizationService;

    // GET /api/programmes -> liste publique (actifs uniquement, triés)
    @GetMapping
    public List<Programme> listeActifs() {
        return programmeRepository.findByActifTrueOrderByOrdreAffichageAsc();
    }

    // GET /api/programmes/admin -> liste complète (admin uniquement)
    @GetMapping("/admin")
    public ResponseEntity<?> listeComplete(HttpServletRequest request) {
        authorizationService.requireAdmin(request);
        return ResponseEntity.ok(programmeRepository.findAll(PageRequest.of(0, 500)).getContent());
    }

    // GET /api/programmes/slug/{slug} -> détail par slug (public)
    @GetMapping("/slug/{slug}")
    public ResponseEntity<Programme> parSlug(@PathVariable String slug) {
        return programmeRepository.findBySlug(slug)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // POST /api/programmes -> créer (admin uniquement)
    @PostMapping
    public ResponseEntity<?> creer(HttpServletRequest request, @Valid @RequestBody ProgrammeRequestDTO dto) {
        authorizationService.requireAdmin(request);

        Programme programme = new Programme();
        programme.setTitre(dto.getTitre());
        programme.setTag(dto.getTag());
        programme.setSlug(dto.getSlug());
        programme.setDescription(dto.getDescription());
        programme.setImageUrl(dto.getImageUrl());
        programme.setActif(dto.isActif());
        programme.setOrdreAffichage(dto.getOrdreAffichage());

        Programme saved = programmeRepository.save(programme);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // PUT /api/programmes/{id} -> modifier (admin uniquement)
    @PutMapping("/{id}")
    public ResponseEntity<?> modifier(HttpServletRequest request, @PathVariable Long id, @Valid @RequestBody ProgrammeRequestDTO dto) {
        authorizationService.requireAdmin(request);

        return programmeRepository.findById(id)
                .map(p -> {
                    p.setTitre(dto.getTitre());
                    p.setTag(dto.getTag());
                    p.setSlug(dto.getSlug());
                    p.setDescription(dto.getDescription());
                    p.setImageUrl(dto.getImageUrl());
                    p.setActif(dto.isActif());
                    p.setOrdreAffichage(dto.getOrdreAffichage());
                    return ResponseEntity.ok(programmeRepository.save(p));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE /api/programmes/{id} -> supprimer (admin uniquement)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> supprimer(HttpServletRequest request, @PathVariable Long id) {
        authorizationService.requireAdmin(request);

        if (!programmeRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        programmeRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
