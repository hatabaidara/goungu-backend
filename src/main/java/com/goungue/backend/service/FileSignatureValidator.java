package com.goungue.backend.service;

import org.springframework.stereotype.Component;

// Vérifie que le contenu réel d'un fichier uploadé correspond à son extension déclarée
// (magic bytes), en plus du contrôle d'extension déjà fait par les contrôleurs —
// défense en profondeur contre un fichier renommé pour contourner la whitelist
// d'extensions (ex. un script renommé en .png).
@Component
public class FileSignatureValidator {

    public boolean estValide(String extension, byte[] contenu) {
        if (contenu == null || extension == null) return false;
        return switch (extension) {
            case ".jpg", ".jpeg" -> demarrePar(contenu, 0, 0xFF, 0xD8, 0xFF);
            case ".png" -> demarrePar(contenu, 0, 0x89, 'P', 'N', 'G');
            case ".gif" -> demarrePar(contenu, 0, 'G', 'I', 'F', '8');
            case ".webp" -> demarrePar(contenu, 0, 'R', 'I', 'F', 'F') && demarrePar(contenu, 8, 'W', 'E', 'B', 'P');
            case ".pdf" -> demarrePar(contenu, 0, '%', 'P', 'D', 'F');
            // Formats Office modernes (docx/pptx/xlsx) : conteneurs ZIP
            case ".docx", ".pptx", ".xlsx" -> demarrePar(contenu, 0, 'P', 'K', 0x03, 0x04);
            // Anciens formats Office (doc/ppt/xls) : conteneur OLE compound
            case ".doc", ".ppt", ".xls" -> demarrePar(contenu, 0, 0xD0, 0xCF, 0x11, 0xE0);
            // ISO BMFF (mp4) : pas de magic bytes fixes en tête, "ftyp" apparaît à l'offset 4
            case ".mp4" -> demarrePar(contenu, 4, 'f', 't', 'y', 'p');
            default -> false;
        };
    }

    private boolean demarrePar(byte[] contenu, int offset, int... attendu) {
        if (contenu.length < offset + attendu.length) return false;
        for (int i = 0; i < attendu.length; i++) {
            if ((contenu[offset + i] & 0xFF) != (attendu[i] & 0xFF)) return false;
        }
        return true;
    }
}
