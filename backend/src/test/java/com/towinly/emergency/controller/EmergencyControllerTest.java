package com.towinly.emergency.controller;

import com.towinly.emergency.dto.SosResponse;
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
 * A success from this endpoint must mean somebody was told, and it carries the
 * plain facts (how many texts, whether family) so the screens can say exactly
 * who was reached. An SOS that reached no one is refused with the same facts
 * and a sentence that points the person at the phone instead.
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
    void anSosThatReachedAContact_answersSuccessWithWhoWasReached() {
        sosReached(1, 2, false);

        ResponseEntity<SosResponse> response = controller.triggerSos(auth);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().contactsTexted()).isEqualTo(1);
        assertThat(response.getBody().contactsTotal()).isEqualTo(2);
        assertThat(response.getBody().familyAlerted()).isFalse();
        assertThat(response.getBody().message()).isNull();
    }

    @Test
    void anSosThatOnlyReachedFamily_answersSuccessAndSaysNoTextWentOut() {
        sosReached(0, 0, true);

        ResponseEntity<SosResponse> response = controller.triggerSos(auth);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().contactsTexted()).isZero();
        assertThat(response.getBody().familyAlerted()).isTrue();
    }

    @Test
    void anSosWithNobodyOnFile_isRefusedAndPointsToTheEmergencyNumber() {
        sosReached(0, 0, false);

        ResponseEntity<SosResponse> response = controller.triggerSos(auth);

        assertThat(response.getStatusCode().is2xxSuccessful()).isFalse();
        assertThat(response.getBody().contactsTotal()).isZero();
        assertThat(response.getBody().message())
                .contains("no emergency contacts")
                .contains("emergency number");
    }

    @Test
    void anSosWhoseTextsAllFailed_isRefusedAndSaysToCallDirectly() {
        sosReached(0, 2, false);

        ResponseEntity<SosResponse> response = controller.triggerSos(auth);

        assertThat(response.getStatusCode().is2xxSuccessful()).isFalse();
        assertThat(response.getBody().contactsTotal()).isEqualTo(2);
        assertThat(response.getBody().message())
                .contains("Could not send SOS")
                .contains("call");
    }
}
