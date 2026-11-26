package com.towinly.emergency.controller;

import com.towinly.common.dto.ErrorResponse;
import com.towinly.emergency.service.EmergencyContactService;
import com.towinly.emergency.service.SosService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * The screens answer any success from this endpoint with "Help sent", so a
 * success must mean somebody was told. An SOS that reached no one is refused
 * with a sentence that points the person at the phone instead.
 */
@ExtendWith(MockitoExtension.class)
class EmergencyControllerTest {

    @Mock EmergencyContactService contactService;
    @Mock SosService sosService;
    @Mock Authentication auth;

    EmergencyController controller;
    UUID elderId;

    @BeforeEach
    void setUp() {
        controller = new EmergencyController(contactService, sosService);
        elderId = UUID.randomUUID();
        when(auth.getName()).thenReturn(elderId.toString());
    }

    private void sosReached(int contactsTexted, int contactsTotal, boolean familyAlerted) {
        when(sosService.triggerSos(elderId))
                .thenReturn(new SosService.SosOutcome(contactsTexted, contactsTotal, familyAlerted));
    }

    @Test
    void anSosThatReachedAContact_answersSuccess() {
        sosReached(1, 2, false);

        ResponseEntity<ErrorResponse> response = controller.triggerSos(auth);

        assertThat(response.getStatusCode().value()).isEqualTo(204);
    }

    @Test
    void anSosThatOnlyReachedFamily_answersSuccess() {
        sosReached(0, 0, true);

        ResponseEntity<ErrorResponse> response = controller.triggerSos(auth);

        assertThat(response.getStatusCode().value()).isEqualTo(204);
    }

    @Test
    void anSosWithNobodyOnFile_isRefusedAndPointsToTheEmergencyNumber() {
        sosReached(0, 0, false);

        ResponseEntity<ErrorResponse> response = controller.triggerSos(auth);

        assertThat(response.getStatusCode().is2xxSuccessful()).isFalse();
        assertThat(response.getBody().getMessage())
                .contains("no emergency contacts")
                .contains("emergency number");
        assertThat(response.getBody().getStatus()).isEqualTo(response.getStatusCode().value());
    }

    @Test
    void anSosWhoseTextsAllFailed_isRefusedAndSaysToCallDirectly() {
        sosReached(0, 2, false);

        ResponseEntity<ErrorResponse> response = controller.triggerSos(auth);

        assertThat(response.getStatusCode().is2xxSuccessful()).isFalse();
        assertThat(response.getBody().getMessage())
                .contains("could not be sent")
                .contains("call");
    }
}
