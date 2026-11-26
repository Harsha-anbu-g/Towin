package com.towinly.emergency.controller;

import com.towinly.common.dto.ErrorResponse;
import com.towinly.emergency.dto.EmergencyContactRequest;
import com.towinly.emergency.dto.EmergencyContactResponse;
import com.towinly.emergency.service.EmergencyContactService;
import com.towinly.emergency.service.SosService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/emergency")
@RequiredArgsConstructor
public class EmergencyController {

    private final EmergencyContactService contactService;
    private final SosService sosService;

    @GetMapping("/contacts")
    public ResponseEntity<List<EmergencyContactResponse>> listContacts(Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(contactService.listContacts(userId));
    }

    @PostMapping("/contacts")
    public ResponseEntity<EmergencyContactResponse> addContact(
            @Valid @RequestBody EmergencyContactRequest request,
            Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(contactService.addContact(userId, request));
    }

    @DeleteMapping("/contacts/{contactId}")
    public ResponseEntity<Void> removeContact(
            @PathVariable UUID contactId,
            Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        contactService.removeContact(contactId, userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * The screens answer any success here with "Help sent", so a success must
     * mean somebody was told. An SOS that reached no one is refused with a
     * sentence that points the person at the phone instead.
     */
    @PostMapping("/sos")
    public ResponseEntity<ErrorResponse> triggerSos(Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        SosService.SosOutcome outcome = sosService.triggerSos(userId);
        if (outcome.reachedAnyone()) {
            return ResponseEntity.noContent().build();
        }
        return outcome.contactsTotal() == 0
                ? refused(HttpStatus.CONFLICT,
                        "You have no emergency contacts yet, so no one was alerted. Please call your local emergency number.")
                : refused(HttpStatus.BAD_GATEWAY,
                        "Your alert could not be sent. Please call your emergency contact directly.");
    }

    private static ResponseEntity<ErrorResponse> refused(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(message, status.value(), LocalDateTime.now()));
    }
}
