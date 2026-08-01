package com.goungue.backend.controller;

import org.springframework.data.domain.PageRequest;
import jakarta.servlet.http.HttpServletRequest;
import com.goungue.backend.dto.ArticleRequestDTO;
import com.goungue.backend.model.Article;
import com.goungue.backend.repository.ArticleRepository;
import com.goungue.backend.service.AuthorizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleRepository articleRepository;
    private final AuthorizationService authorizationService;

    // GET /api/articles -> liste publique (seulement les articles publiés)
    @GetMapping
    public List<Article> listePubliee() {
        return articleRepository.findByPublieTrue();
    }

    // GET /api/articles/admin -> liste complète pour l'admin (publiés + brouillons)
    @GetMapping("/admin")
    public ResponseEntity<?> listeComplete(HttpServletRequest request) {
        authorizationService.requireAdmin(request);
        return ResponseEntity.ok(articleRepository.findAll(PageRequest.of(0, 500)).getContent());
    }

    // GET /api/articles/{id} -> détail d'un article (brouillon visible par l'admin uniquement)
    @GetMapping("/{id}")
    public ResponseEntity<?> detail(HttpServletRequest request, @PathVariable Long id) {
        Article article = articleRepository.findById(id).orElse(null);
        if (article == null) {
            return ResponseEntity.notFound().build();
        }
        if (!article.isPublie()) {
            authorizationService.requireAdmin(request);
        }
        return ResponseEntity.ok(article);
    }

    // POST /api/articles -> créer un article (admin)
    @PostMapping
    public ResponseEntity<?> creer(HttpServletRequest request, @Valid @RequestBody ArticleRequestDTO dto) {
        authorizationService.requireAdmin(request);

        Article article = new Article();
        article.setTitre(dto.getTitre());
        article.setCategorie(dto.getCategorie());
        article.setContenu(dto.getContenu());
        article.setImageUrl(dto.getImageUrl());
        article.setTempsLecture(dto.getTempsLecture());
        article.setPublie(dto.isPublie());

        Article saved = articleRepository.save(article);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // PUT /api/articles/{id} -> modifier un article (admin)
    @PutMapping("/{id}")
    public ResponseEntity<?> modifier(HttpServletRequest request, @PathVariable Long id, @Valid @RequestBody ArticleRequestDTO dto) {
        authorizationService.requireAdmin(request);

        return articleRepository.findById(id)
                .map(article -> {
                    article.setTitre(dto.getTitre());
                    article.setCategorie(dto.getCategorie());
                    article.setContenu(dto.getContenu());
                    article.setImageUrl(dto.getImageUrl());
                    article.setTempsLecture(dto.getTempsLecture());
                    article.setPublie(dto.isPublie());
                    return ResponseEntity.ok(articleRepository.save(article));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE /api/articles/{id} -> supprimer un article (admin)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> supprimer(HttpServletRequest request, @PathVariable Long id) {
        authorizationService.requireAdmin(request);

        if (!articleRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        articleRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
