package com.towinly.emergency;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.towinly.block.service.BlockService;
import com.towinly.common.entity.User;
import com.towinly.common.enums.FamilyLinkStatus;
import com.towinly.common.exception.GlobalExceptionHandler;
import com.towinly.common.repository.UserRepository;
import com.towinly.connection.repository.ConnectionRepository;
import com.towinly.emergency.controller.EmergencyController;
import com.towinly.emergency.entity.EmergencyContact;
import com.towinly.emergency.repository.EmergencyContactRepository;
import com.towinly.emergency.security.SosRateLimiter;
import com.towinly.emergency.service.EmergencyContactService;
import com.towinly.emergency.service.SosService;
import com.towinly.family.entity.FamilyLink;
import com.towinly.family.repository.FamilyAlertRepository;
import com.towinly.family.repository.FamilyLinkRepository;
import com.towinly.notification.service.ExpoPushService;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.rest.api.v2010.account.MessageCreator;
import com.twilio.type.PhoneNumber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The SOS decision table, one test per box: what the texts did (none on file,
 * every one failed, some sent, every one sent) against what family could see
 * (none, alerted, blocked). Each box goes in as a real request and is checked
 * on the way out, as the status and the exact answer the screens read.
 *
 * Real here: the route, the controller, both services, the rate limiter, the
 * error handler and the JSON writer. Faked: the database, the text service
 * (Twilio) and the push service, the three things outside this process.
 *
 * The table is src/test/resources/sos/decision-table.json. The website's SOS
 * button tests read the same file, so a change to this answer that the screens
 * were not taught fails over there.
 */
class SosDecisionTableTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final JsonNode TABLE = readTable();

    private final UUID elderId = UUID.randomUUID();
    private final UUID familyId = UUID.randomUUID();
    private final User elder = User.builder().id(elderId).username("marge").fullName("Marge Elder").build();
    private final Authentication auth = new UsernamePasswordAuthenticationToken(elderId.toString(), null);

    private final EmergencyContactRepository contactRepository = mock(EmergencyContactRepository.class);
    private final FamilyLinkRepository familyLinkRepository = mock(FamilyLinkRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final BlockService blockService = mock(BlockService.class);
    private final ExpoPushService expoPushService = mock(ExpoPushService.class);

    private SosService sosService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        EmergencyContactService contactService = new EmergencyContactService(contactRepository, userRepository);
        sosService = new SosService(contactService, new SosRateLimiter(), familyLinkRepository,
                mock(FamilyAlertRepository.class), mock(ConnectionRepository.class), userRepository,
                expoPushService, blockService);
        textingSwitchedOn(true);
        when(userRepository.getReferenceById(elderId)).thenReturn(elder);
        when(userRepository.findById(elderId)).thenReturn(Optional.of(elder));
        mockMvc = MockMvcBuilders.standaloneSetup(new EmergencyController(contactService, sosService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ── the one rule ─────────────────────────────────────────────────────────

    @ParameterizedTest(name = "{0}")
    @MethodSource("everyBox")
    void aSuccessAlwaysMeansSomebodyWasTold(JsonNode box) throws Exception {
        try (FakeTwilio texts = arrange(box)) {
            MvcResult answer = pressSos().andReturn();

            // Judged by what was really sent, not by what the answer says about itself.
            boolean somebodyWasTold = texts.accepted() > 0 || aFamilyPhoneRang();
            assertThat(HttpStatus.valueOf(answer.getResponse().getStatus()).is2xxSuccessful())
                    .as("a success must mean somebody was told")
                    .isEqualTo(somebodyWasTold);
        }
    }

    // ── every box, word for word ─────────────────────────────────────────────

    @ParameterizedTest(name = "{0}")
    @MethodSource("everyBox")
    void everyBoxAnswersExactlyWhatTheScreensRead(JsonNode box) throws Exception {
        try (FakeTwilio texts = arrange(box)) {
            pressSos()
                    .andExpect(status().is(box.at("/answer/status").asInt()))
                    .andExpect(content().json(box.at("/answer/body").toString(), JsonCompareMode.STRICT));
        }
    }

    @Test
    void theTableCoversEveryBoxOfTheGrid() {
        // A deleted row would otherwise leave a hole that no test notices.
        Set<String> boxes = new HashSet<>();
        everyBox().forEach(box -> boxes.add(textsRow(box.getPayload().get("given"))
                + " x " + box.getPayload().at("/given/family").asText()));

        Set<String> grid = new HashSet<>();
        for (String texts : List.of("none on file", "every one failed", "some sent", "every one sent")) {
            for (String family : List.of("none", "alerted", "blocked")) {
                grid.add(texts + " x " + family);
            }
        }
        assertThat(boxes).isEqualTo(grid);
        assertThat(TABLE.get("boxes")).hasSize(grid.size());
    }

    // ── pressing again ───────────────────────────────────────────────────────

    @ParameterizedTest(name = "{0}")
    @MethodSource("boxesThatReachSomeone")
    void afterAnSosThatReachedSomeone_aSecondPressIsToldItWasAlreadySent(JsonNode box) throws Exception {
        try (FakeTwilio texts = arrange(box)) {
            pressSos();

            pressSos()
                    .andExpect(status().is(TABLE.at("/secondPress/status").asInt()))
                    .andExpect(jsonPath("$.message").value(TABLE.at("/secondPress/message").asText()));
            // Nobody is texted a second time.
            assertThat(texts.asked()).isEqualTo(box.at("/given/contacts").asInt());
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("boxesThatReachNoOne")
    void afterAnSosThatReachedNoOne_theNextPressIsTriedAgain(JsonNode box) throws Exception {
        try (FakeTwilio texts = arrange(box)) {
            pressSos();

            // Not "already sent": nothing was. The same honest refusal, after a real second try.
            pressSos().andExpect(status().is(box.at("/answer/status").asInt()));
            assertThat(texts.asked()).isEqualTo(2 * box.at("/given/contacts").asInt());
        }
    }

    // ── the likeliest way a live server reaches nobody ───────────────────────

    @Test
    void whenTextingIsSwitchedOff_theAnswerIsARefusalNotASuccess() throws Exception {
        contacts(1);
        textingSwitchedOn(false);

        try (FakeTwilio texts = new FakeTwilio(Set.of())) {
            pressSos()
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.contactsTexted").value(0))
                    .andExpect(jsonPath("$.message").value("Could not send SOS. Please call your emergency contact directly."));
            assertThat(texts.asked()).isZero();
        }
    }

    // ── the situation ────────────────────────────────────────────────────────

    private ResultActions pressSos() throws Exception {
        // Asked for the way the website and the phone app ask: JSON first.
        return mockMvc.perform(post("/api/emergency/sos").principal(auth)
                .header("Accept", "application/json, text/plain, */*"));
    }

    private FakeTwilio arrange(JsonNode box) {
        JsonNode given = box.get("given");
        contacts(given.get("contacts").asInt());
        family(given.get("family").asText());
        return new FakeTwilio(IntStream.range(0, given.get("textsThatFail").asInt())
                .mapToObj(SosDecisionTableTest::phone)
                .collect(Collectors.toSet()));
    }

    private void contacts(int howMany) {
        when(contactRepository.findByElderId(elderId)).thenReturn(IntStream.range(0, howMany)
                .mapToObj(i -> EmergencyContact.builder().name("Contact " + i).phone(phone(i)).build())
                .toList());
    }

    private static String phone(int i) {
        return "+1555111000" + i;
    }

    private void family(String column) {
        switch (column) {
            case "none" -> { }
            case "alerted" -> oneFamilyMember();
            case "blocked" -> {
                oneFamilyMember();
                when(blockService.hiddenFor(elderId)).thenReturn(Set.of(familyId));
            }
            default -> throw new IllegalArgumentException("Unknown family column in the table: " + column);
        }
    }

    private void oneFamilyMember() {
        when(familyLinkRepository.countByElderIdAndStatusIn(eq(elderId), anyCollection())).thenReturn(1L);
        when(familyLinkRepository.findByElderIdAndStatus(elderId, FamilyLinkStatus.ACTIVE))
                .thenReturn(List.of(FamilyLink.builder()
                        .elder(elder)
                        .familyUser(User.builder().id(familyId).build())
                        .status(FamilyLinkStatus.ACTIVE)
                        .build()));
    }

    private boolean aFamilyPhoneRang() {
        return !mockingDetails(expoPushService).getInvocations().isEmpty();
    }

    private void textingSwitchedOn(boolean on) {
        ReflectionTestUtils.setField(sosService, "accountSid", on ? "AC-test" : "");
        ReflectionTestUtils.setField(sosService, "authToken", on ? "token-test" : "");
        ReflectionTestUtils.setField(sosService, "fromNumber", on ? "+15550009999" : "");
    }

    /** A stand-in for the text service. Texts to the refused numbers fail; the rest go out. */
    private static final class FakeTwilio implements AutoCloseable {
        private final MockedStatic<Twilio> twilio = mockStatic(Twilio.class);
        private final MockedStatic<Message> message = mockStatic(Message.class);
        private final AtomicInteger asked = new AtomicInteger();
        private final AtomicInteger accepted = new AtomicInteger();

        FakeTwilio(Set<String> refusedNumbers) {
            MessageCreator refusing = mock(MessageCreator.class);
            MessageCreator accepting = mock(MessageCreator.class);
            when(refusing.create()).thenAnswer(call -> {
                asked.incrementAndGet();
                throw new RuntimeException("twilio down");
            });
            when(accepting.create()).thenAnswer(call -> {
                asked.incrementAndGet();
                accepted.incrementAndGet();
                return null;
            });
            message.when(() -> Message.creator(any(PhoneNumber.class), any(PhoneNumber.class), anyString()))
                    .thenAnswer(call -> {
                        PhoneNumber to = call.getArgument(0);
                        return refusedNumbers.contains(to.getEndpoint()) ? refusing : accepting;
                    });
        }

        int asked() {
            return asked.get();
        }

        int accepted() {
            return accepted.get();
        }

        @Override
        public void close() {
            message.close();
            twilio.close();
        }
    }

    // ── the table ────────────────────────────────────────────────────────────

    static Stream<Named<JsonNode>> everyBox() {
        return StreamSupport.stream(TABLE.get("boxes").spliterator(), false)
                .map(box -> Named.of(box.get("box").asText(), box));
    }

    static Stream<Named<JsonNode>> boxesThatReachSomeone() {
        return everyBox().filter(box -> answersSuccess(box.getPayload()));
    }

    static Stream<Named<JsonNode>> boxesThatReachNoOne() {
        return everyBox().filter(box -> !answersSuccess(box.getPayload()));
    }

    private static boolean answersSuccess(JsonNode box) {
        return HttpStatus.valueOf(box.at("/answer/status").asInt()).is2xxSuccessful();
    }

    private static String textsRow(JsonNode given) {
        int contacts = given.get("contacts").asInt();
        int failing = given.get("textsThatFail").asInt();
        if (contacts == 0) return "none on file";
        if (failing == contacts) return "every one failed";
        return failing == 0 ? "every one sent" : "some sent";
    }

    private static JsonNode readTable() {
        try (InputStream in = SosDecisionTableTest.class.getResourceAsStream("/sos/decision-table.json")) {
            return JSON.readTree(in);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the SOS decision table", e);
        }
    }
}
