package com.goungue.backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import com.goungue.backend.exception.ForbiddenException;
import com.goungue.backend.model.RendezVous;
import com.goungue.backend.model.Utilisateur;
import com.goungue.backend.repository.RendezVousRepository;
import com.goungue.backend.repository.UtilisateurRepository;
import com.goungue.backend.service.AuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/rendez-vous")
@RequiredArgsConstructor
public class RendezVousController {

    private final RendezVousRepository rendezVousRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final AuthorizationService authorizationService;

    private Map<String, Object> versReponse(RendezVous r) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", r.getId());
        map.put("mentorId", r.getMentorId());
        map.put("jeuneId", r.getJeuneId());
        map.put("dateHeure", r.getDateHeure());
        map.put("sujet", r.getSujet());
        map.put("notes", r.getNotes());
        map.put("statut", r.getStatut());

        utilisateurRepository.findById(r.getJeuneId()).ifPresent(j -> {
            map.put("jeunePrenom", j.getPrenom());
            map.put("jeuneNom", j.getNom());
        });
        utilisateurRepository.findById(r.getMentorId()).ifPresent(m -> {
            map.put("mentorPrenom", m.getPrenom());
            map.put("mentorNom", m.getNom());
        });

        return map;
    }

    @GetMapping("/mentor")
    public ResponseEntity<?> mesRendezVousMentor(HttpServletRequest request) {
        Utilisateur mentor = authorizationService.requireUtilisateur(request);
        if (!"mentor".equals(mentor.getRole()) && !"admin".equals(mentor.getRole())) {
            throw new ForbiddenException("Accès réservé aux mentors");
        }

        List<Map<String, Object>> liste = rendezVousRepository.findByMentorId(mentor.getId()).stream()
                .sorted((a, b) -> a.getDateHeure().compareTo(b.getDateHeure()))
                .map(this::versReponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(liste);
    }

    @GetMapping("/jeune")
    public ResponseEntity<?> mesRendezVousJeune(HttpServletRequest request) {
        Utilisateur jeune = authorizationService.requireUtilisateur(request);

        List<Map<String, Object>> liste = rendezVousRepository.findByJeuneId(jeune.getId()).stream()
                .sorted((a, b) -> a.getDateHeure().compareTo(b.getDateHeure()))
                .map(this::versReponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(liste);
    }

    // GET /api/rendez-vous/parent -> le parent connecté voit les rendez-vous de son/ses enfant(s)
    @GetMapping("/parent")
    public ResponseEntity<?> mesRendezVousParent(HttpServletRequest request) {
        Utilisateur parent = authorizationService.requireUtilisateur(request);
        if (!"parent".equals(parent.getRole()) && !"admin".equals(parent.getRole())) {
            throw new ForbiddenException("Accès réservé aux parents");
        }

        List<Long> idsEnfants = utilisateurRepository.findByParentId(parent.getId()).stream()
                .map(Utilisateur::getId)
                .collect(Collectors.toList());

        List<Map<String, Object>> liste = rendezVousRepository.findByJeuneIdIn(idsEnfants).stream()
                .sorted((a, b) -> a.getDateHeure().compareTo(b.getDateHeure()))
                .map(this::versReponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(liste);
    }

    @PostMapping
    public ResponseEntity<?> creer(HttpServletRequest request, @RequestBody Map<String, String> body) {
        Utilisateur mentor = authorizationService.requireUtilisateur(request);
        if (!"mentor".equals(mentor.getRole()) && !"admin".equals(mentor.getRole())) {
            throw new ForbiddenException("Accès réservé aux mentors");
        }

        Long jeuneId;
        try {
            jeuneId = Long.parseLong(body.get("jeuneId"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("jeuneId invalide");
        }

        Utilisateur jeune = utilisateurRepository.findById(jeuneId).orElse(null);
        if (jeune == null || !"jeune".equals(jeune.getRole())) {
            return ResponseEntity.badRequest().body("Jeune invalide");
        }
        if (!mentor.getId().equals(jeune.getMentorId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Ce jeune ne vous est pas assigné");
        }

        String sujet = body.get("sujet");
        if (sujet == null || sujet.isBlank()) {
            return ResponseEntity.badRequest().body("Le sujet est requis");
        }

        LocalDateTime dateHeure;
        try {
            dateHeure = LocalDateTime.parse(body.get("dateHeure"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Date/heure invalide");
        }

        RendezVous rdv = new RendezVous();
        rdv.setMentorId(mentor.getId());
        rdv.setJeuneId(jeuneId);
        rdv.setDateHeure(dateHeure);
        rdv.setSujet(sujet);
        rdv.setNotes(body.get("notes"));
        rdv.setStatut("PLANIFIE");
        rdv.setCreatedAt(LocalDateTime.now());

        rendezVousRepository.save(rdv);

        return ResponseEntity.status(HttpStatus.CREATED).body(versReponse(rdv));
    }

    @PutMapping("/{id}/statut")
    public ResponseEntity<?> changerStatut(HttpServletRequest request, @PathVariable Long id, @RequestBody Map<String, String> body) {
        Utilisateur mentor = authorizationService.requireUtilisateur(request);

        RendezVous rdv = rendezVousRepository.findById(id).orElse(null);
        if (rdv == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Rendez-vous non trouvé");
        }
        if (!rdv.getMentorId().equals(mentor.getId()) && !"admin".equals(mentor.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Ce rendez-vous ne vous appartient pas");
        }

        String nouveauStatut = body.get("statut");
        List<String> statutsValides = List.of("PLANIFIE", "TERMINE", "ANNULE");
        if (nouveauStatut == null || !statutsValides.contains(nouveauStatut)) {
            return ResponseEntity.badRequest().body("Statut invalide");
        }

        rdv.setStatut(nouveauStatut);
        rendezVousRepository.save(rdv);

        return ResponseEntity.ok(versReponse(rdv));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> supprimer(HttpServletRequest request, @PathVariable Long id) {
        Utilisateur mentor = authorizationService.requireUtilisateur(request);

        RendezVous rdv = rendezVousRepository.findById(id).orElse(null);
        if (rdv == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Rendez-vous non trouvé");
        }
        if (!rdv.getMentorId().equals(mentor.getId()) && !"admin".equals(mentor.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Ce rendez-vous ne vous appartient pas");
        }

        rendezVousRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Rendez-vous supprimé"));
    }
}
