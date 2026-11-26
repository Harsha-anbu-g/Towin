package com.towinly.emergency.service;

import com.towinly.block.service.BlockService;
import com.towinly.common.entity.User;
import com.towinly.common.enums.FamilyAlertType;
import com.towinly.common.enums.FamilyLinkStatus;
import com.towinly.common.repository.UserRepository;
import com.towinly.common.service.DisplayNameResolver;
import com.towinly.connection.repository.ConnectionRepository;
import com.towinly.emergency.entity.EmergencyContact;
import com.towinly.emergency.security.SosRateLimiter;
import com.towinly.family.entity.FamilyAlert;
import com.towinly.family.repository.FamilyAlertRepository;
import com.towinly.family.repository.FamilyLinkRepository;
import com.towinly.notification.service.ExpoPushService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class SosService {

    private final EmergencyContactService contactService;
    private final SosRateLimiter sosRateLimiter;
    private final FamilyLinkRepository familyLinkRepository;
    private final FamilyAlertRepository familyAlertRepository;
    private final ConnectionRepository connectionRepository;
    private final UserRepository userRepository;
    private final ExpoPushService expoPushService;
    private final BlockService blockService;

    @Value("${twilio.account-sid:}")
    private String accountSid;

    @Value("${twilio.auth-token:}")
    private String authToken;

    @Value("${twilio.from-number:}")
    private String fromNumber;

    /**
     * What one SOS actually did. A text counts once the SMS provider accepted it,
     * which is not the same as the contact having read it. familyAlerted means at
     * least one family member can see the alert in their Towinly.
     */
    public record SosOutcome(int contactsTexted, int contactsTotal, boolean familyAlerted) {
        public boolean reachedAnyone() {
            return contactsTexted > 0 || familyAlerted;
        }
    }

    public SosOutcome triggerSos(UUID elderId) {
        sosRateLimiter.check(elderId);
        List<EmergencyContact> contacts = contactService.getContactEntities(elderId);
        int contactsTexted = 0;
        if (contacts.isEmpty()) {
            log.warn("SOS triggered by elder {} but no emergency contacts found", elderId);
        } else {
            for (EmergencyContact contact : contacts) {
                // Says why this phone got it and from where: the text comes from a
                // number the contact has never seen. No name goes in it, so the SMS
                // provider still learns nothing but the phone number.
                if (sendSms(contact.getPhone(),
                        "URGENT: Someone who chose you as their emergency contact on Towinly pressed SOS"
                                + " and needs immediate help. Please call them right away.")) {
                    contactsTexted++;
                }
            }
            log.info("SOS sent to {} of {} contacts for elder {}", contactsTexted, contacts.size(), elderId);
        }
        // In-app family alert (never email/SMS): elder-level safety, always written.
        boolean alertWritten = recordFamilyAlert(elderId, () -> userRepository.getReferenceById(elderId),
                FamilyAlertType.SOS,
                "Pressed the SOS button and may need help right away.");
        boolean familyAlerted = alertWritten && pingFamily(elderId) > 0;
        SosOutcome outcome = new SosOutcome(contactsTexted, contacts.size(), familyAlerted);
        if (!outcome.reachedAnyone()) {
            // Nobody was told, so the next press must not be answered "already sent".
            sosRateLimiter.forgetCooldown(elderId);
            log.warn("SOS from elder {} reached no one", elderId);
        }
        return outcome;
    }

    /**
     * An SOS must not wait for a family member to open the app: ping the phone
     * of each one who can see the alert. Someone behind a block is left out,
     * exactly as FamilyService.getAlerts leaves the alert out of their feed.
     * The lock screen shows the elder's name over a fixed sentence, like every
     * other ping, and the tap opens their updates.
     * @return how many family members can see the alert
     */
    private int pingFamily(UUID elderId) {
        Set<UUID> hidden = blockService.hiddenFor(elderId);
        List<UUID> family = familyLinkRepository.findByElderIdAndStatus(elderId, FamilyLinkStatus.ACTIVE).stream()
                .map(link -> link.getFamilyUser().getId())
                .filter(familyId -> !hidden.contains(familyId))
                .toList();
        if (family.isEmpty()) return 0;
        String elderName = userRepository.findById(elderId).map(DisplayNameResolver::fromUser).orElse(null);
        family.forEach(familyId -> expoPushService.sendToUser(familyId, elderName,
                "pressed SOS and may need help right away.", Map.of("type", "family_alert")));
        return family.size();
    }

    public void notifyFirstMeet(UUID elderId, UUID connectionId) {
        List<EmergencyContact> contacts = contactService.getContactEntities(elderId);
        if (!contacts.isEmpty()) {
            contacts.forEach(contact -> sendSms(contact.getPhone(),
                    "Your contact has arranged their first in-person meeting (connection: " + connectionId + "). Stay alert."));
            log.info("FIRST_MEET notification sent to {} contacts for elder {}", contacts.size(), elderId);
        }
        // Connection information: written ONLY when the elder shares this
        // friendship with family, and the helper is named only then (decision 5).
        connectionRepository.findById(connectionId)
                .filter(connection -> Boolean.TRUE.equals(connection.getSharedWithFamily()))
                .ifPresent(connection -> {
                    User helper = connection.getOtherUser(elderId);
                    recordFamilyAlert(elderId, () -> userRepository.getReferenceById(elderId),
                            FamilyAlertType.FIRST_MEET,
                            "Planned a first in-person meeting with " + displayName(helper) + ".");
                });
    }

    /**
     * Reunions (2026-10-26): the elder approved the plan for a reunion with old
     * classmates or colleagues. Emergency contacts get the same kind of SMS a
     * first meet sends; family get one in-app alert (type REUNION), never SMS.
     * Called when the plan is approved, which is always before the day itself.
     */
    public void notifyReunionPlanned(UUID elderId, String plannedOn, String venue) {
        List<EmergencyContact> contacts = contactService.getContactEntities(elderId);
        if (!contacts.isEmpty()) {
            contacts.forEach(contact -> sendSms(contact.getPhone(),
                    "Your contact has a reunion with old friends planned on " + plannedOn
                            + " at " + venue + ". A trusted person is organising it."));
            log.info("REUNION notification sent to {} contacts for elder {}", contacts.size(), elderId);
        }
        recordFamilyAlert(elderId, () -> userRepository.getReferenceById(elderId),
                FamilyAlertType.REUNION,
                "Planned a reunion with old friends on " + plannedOn + " at " + venue + ".");
    }

    private static final int INACTIVITY_DAYS = 5;

    public void sendSmsPublic(String toNumber, String body) {
        if (accountSid.isBlank() || authToken.isBlank() || fromNumber.isBlank()) {
            log.info("Twilio not configured — SMS suppressed (dev mode)");
            return;
        }
        try {
            com.twilio.Twilio.init(accountSid, authToken);
            com.twilio.rest.api.v2010.account.Message.creator(
                    new com.twilio.type.PhoneNumber(toNumber),
                    new com.twilio.type.PhoneNumber(fromNumber),
                    body
            ).create();
            log.info("SMS sent successfully");
        } catch (Exception e) {
            log.error("Failed to send OTP SMS: {}", e.getMessage());
            throw new RuntimeException("Could not send verification code: " + e.getMessage());
        }
    }

    /**
     * One inactivity event per elder: SMS every legacy emergency contact
     * (unchanged behavior) and write ONE in-app family_alerts row.
     * The 7-day cooldown stays with the caller (InactivityCheckService).
     */
    public void sendInactivityAlert(User elder) {
        List<EmergencyContact> contacts = contactService.getContactEntities(elder.getId());
        contacts.forEach(contact -> sendSms(contact.getPhone(),
                "Your contact on Towinly has not been active for " + INACTIVITY_DAYS +
                " days. Please check in on them."));
        recordFamilyAlert(elder.getId(), () -> elder,
                FamilyAlertType.INACTIVITY,
                "Has not been active on Towinly for " + INACTIVITY_DAYS + " days. A check-in may help.");
    }

    /**
     * Writes one family_alerts row iff the elder has >=1 ACTIVE family link. In-app only.
     * @return true when a row was written
     */
    private boolean recordFamilyAlert(UUID elderId, Supplier<User> elderRef,
                                      FamilyAlertType type, String body) {
        long activeLinks = familyLinkRepository.countByElderIdAndStatusIn(
                elderId, List.of(FamilyLinkStatus.ACTIVE));
        if (activeLinks == 0) return false;
        familyAlertRepository.save(FamilyAlert.builder()
                .elder(elderRef.get())
                .type(type.name())
                .body(body)
                .build());
        log.info("Family alert {} recorded for elder {}", type, elderId);
        return true;
    }

    private String displayName(User user) {
        return DisplayNameResolver.fromUser(user);
    }

    /** @return true when the SMS provider accepted the text; false when it was suppressed or refused */
    private boolean sendSms(String toNumber, String body) {
        if (accountSid.isBlank() || authToken.isBlank() || fromNumber.isBlank()) {
            log.info("Twilio not configured — SMS suppressed (dev mode)");
            return false;
        }
        try {
            com.twilio.Twilio.init(accountSid, authToken);
            com.twilio.rest.api.v2010.account.Message.creator(
                    new com.twilio.type.PhoneNumber(toNumber),
                    new com.twilio.type.PhoneNumber(fromNumber),
                    body
            ).create();
            log.info("SMS sent successfully");
            return true;
        } catch (Exception e) {
            log.error("Failed to send SMS: {}", e.getMessage());
            return false;
        }
    }
}
