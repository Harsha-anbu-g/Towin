package com.towinly.emergency.controller;

import com.towinly.emergency.dto.EmergencyContactRequest;
import com.towinly.emergency.dto.EmergencyContactResponse;
import com.towinly.emergency.dto.SosResponse;
import com.towinly.emergency.service.EmergencyContactService;
import com.towinly.emergency.service.SosService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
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
     * A success here means somebody was told, and says who: how many emergency
     * contacts were texted and whether family can see it. An SOS that reached
     * no one is refused with the same facts and a sentence that points the
     * person at the phone instead.
     */
    @PostMapping("/sos")
    public ResponseEntity<SosResponse> triggerSos(Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        SosService.SosOutcome outcome = sosService.triggerSos(userId);
        if (outcome.reachedAnyone()) {
            return ResponseEntity.ok(answer(outcome, null));
        }
        return outcome.contactsTotal() == 0
                ? ResponseEntity.status(HttpStatus.CONFLICT).body(answer(outcome,
                        "You have no emergency contacts yet, so no one was alerted. Please call your local emergency number."))
                : ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(answer(outcome,
                        "Could not send SOS. Please call your emergency contact directly."));
    }

    private static SosResponse answer(SosService.SosOutcome outcome, String message) {
        return new SosResponse(outcome.contactsTexted(), outcome.contactsTotal(), outcome.familyAlerted(), message);
    }
}
