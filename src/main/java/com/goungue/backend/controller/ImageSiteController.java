package com.goungue.backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import com.goungue.backend.model.ImageSite;
import com.goungue.backend.repository.ImageSiteRepository;
import com.goungue.backend.service.AuthorizationService;
import com.goungue.backend.service.FileSignatureValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class ImageSiteController {

    private final ImageSiteRepository imageSiteRepository;
    private final AuthorizationService authorizationService;
    private final FileSignatureValidator fileSignatureValidator;

    private static final String UPLOAD_DIR = "uploads";
    // .svg volontairement exclu : un SVG peut embarquer du JavaScript et est servi tel
    // quel depuis /uploads/**, ce qui en fait un vecteur de XSS stocké.
    private static final Set<String> EXTENSIONS_AUTORISEES = Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif");
    private static final Pattern CLE_VALIDE = Pattern.compile("^[a-zA-Z0-9_-]+$");

    // POST /api/images -> upload ou remplace une image pour une clé donnée (admin uniquement)
    @PostMapping
    public ResponseEntity<?> uploadImage(
            HttpServletRequest request,
            @RequestParam("cle") String cle,
            @RequestParam("fichier") MultipartFile fichier
    ) {
        authorizationService.requireAdmin(request);

        if (cle == null || !CLE_VALIDE.matcher(cle).matches()) {
            return ResponseEntity.badRequest().body("Clé invalide (lettres, chiffres, - et _ uniquement)");
        }

        String nomOriginal = fichier.getOriginalFilename();
        String extension = (nomOriginal != null && nomOriginal.contains("."))
                ? nomOriginal.substring(nomOriginal.lastIndexOf(".")).toLowerCase()
                : "";
        if (!EXTENSIONS_AUTORISEES.contains(extension)) {
            return ResponseEntity.badRequest().body("Format d'image non autorisé (jpg, jpeg, png, webp, gif uniquement)");
        }

        try {
            byte[] contenu = fichier.getBytes();
            if (!fileSignatureValidator.estValide(extension, contenu)) {
                return ResponseEntity.badRequest().body("Le contenu du fichier ne correspond pas à son extension");
            }

            // Crée le dossier uploads s'il n'existe pas
            Path dossier = Paths.get(UPLOAD_DIR);
            if (!Files.exists(dossier)) {
                Files.createDirectories(dossier);
            }

            String nomFichier = cle + "_" + UUID.randomUUID() + extension;

            // Sauvegarde le fichier sur le disque
            Path chemin = dossier.resolve(nomFichier);
            Files.write(chemin, contenu);

            String url = "/uploads/" + nomFichier;

            // Cherche si une image existe déjà pour cette clé
            ImageSite image = imageSiteRepository.findByCle(cle).orElse(new ImageSite());
            image.setCle(cle);
            image.setNomFichier(nomFichier);
            image.setUrl(url);
            image.setUpdatedAt(java.time.LocalDateTime.now());

            ImageSite saved = imageSiteRepository.save(image);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur lors de l'upload : " + e.getMessage());
        }
    }

    // GET /api/images -> liste toutes les images
    @GetMapping
    public List<ImageSite> liste() {
        return imageSiteRepository.findAll(PageRequest.of(0, 500)).getContent();
    }

    // GET /api/images/{cle} -> récupère l'image par sa clé
    @GetMapping("/{cle}")
    public ResponseEntity<ImageSite> parCle(@PathVariable String cle) {
        return imageSiteRepository.findByCle(cle)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}