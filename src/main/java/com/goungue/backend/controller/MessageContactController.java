package com.goungue.backend.controller;

import org.springframework.data.domain.PageRequest;
import jakarta.servlet.http.HttpServletRequest;
import com.goungue.backend.dto.MessageContactRequestDTO;
import com.goungue.backend.model.MessageContact;
import com.goungue.backend.repository.MessageContactRepository;
import com.goungue.backend.service.AuthorizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contact")
@RequiredArgsConstructor
public class MessageContactController {

    private final MessageContactRepository messageContactRepository;
    private final AuthorizationService authorizationService;

    // POST /api/contact -> envoyer un message (public, depuis le formulaire)
    @PostMapping
    public ResponseEntity<MessageContact> creer(@Valid @RequestBody MessageContactRequestDTO dto) {
        MessageContact message = new MessageContact();
        message.setName(dto.getName());
        message.setEmail(dto.getEmail());
        message.setSubject(dto.getSubject());
        message.setMessage(dto.getMessage());

        MessageContact saved = messageContactRepository.save(message);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // GET /api/contact -> liste tous les messages (admin uniquement)
    @GetMapping
    public ResponseEntity<?> liste(HttpServletRequest request) {
        authorizationService.requireAdmin(request);
        return ResponseEntity.ok(messageContactRepository.findAll(PageRequest.of(0, 500)).getContent());
    }

    // PUT /api/contact/{id}/lu -> marquer un message comme lu (admin uniquement)
    @PutMapping("/{id}/lu")
    public ResponseEntity<?> marquerLu(HttpServletRequest request, @PathVariable Long id) {
        authorizationService.requireAdmin(request);

        return messageContactRepository.findById(id)
                .map(m -> {
                    m.setLu(true);
                    return ResponseEntity.ok(messageContactRepository.save(m));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
