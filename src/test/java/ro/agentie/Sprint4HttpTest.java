package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.NoOpResponseErrorHandler;
import org.springframework.web.client.RestTemplate;

import ro.agentie.domain.client.DecizieClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "agentie.security.secretara-password=secretary-http-test",
                "agentie.security.agent-password=agent-http-test",
                "agentie.security.manager-password=manager-http-test"
        })
class Sprint4HttpTest extends TransactionPersistenceSupport {
    @LocalServerPort int port;
    @Autowired DataSource dataSource;

    @Test
    void resourcesValidateInputAndReturnFollowableLocations() {
        var response =
                send(
                        "secretara",
                        HttpMethod.POST,
                        "/api/persoane",
                        Map.of(
                                "nume",
                                "Ionescu",
                                "prenume",
                                "Maria",
                                "telefon",
                                "0711223344",
                                "email",
                                "maria@example.test",
                                "adresa",
                                "Iasi"));
        assertEquals(HttpStatus.CREATED, response.getStatusCode(), response.getBody());
        int clientId = field(response, "$.id");
        var client = get(location(response));
        assertEquals("Maria", field(client, "$.prenume"));
        assertFalse(client.getBody().contains("persistenceId"));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                send("secretara", HttpMethod.POST, "/api/persoane", Map.of("email", "bad"))
                        .getStatusCode());
        assertEquals(
                HttpStatus.NOT_FOUND,
                send("agent", HttpMethod.GET, "/api/oferte/2147483647", null).getStatusCode());
        assertEquals("NOUA", field(get("/api/oferte/" + sample.ofertaVanzareId()), "$.stare"));
        assertInstanceOf(List.class, field(get("/api/cereri"), "$"));
    }

    @Test
    void staffCanCreateAndActivateAListingOverHttp() {
        var property =
                Map.of(
                        "proprietarId",
                        sample.proprietarId(),
                        "zonaId",
                        sample.zonaCopouId(),
                        "tip",
                        "APARTAMENT",
                        "adresa",
                        "Bd. Carol I 40",
                        "suprafata",
                        78,
                        "camere",
                        3,
                        "etaj",
                        2);
        var listing =
                send(
                        "secretara",
                        HttpMethod.POST,
                        "/api/oferte/cu-proprietate",
                        Map.of(
                                "proprietate",
                                property,
                                "tip",
                                "VANZARE",
                                "descriere",
                                "Apartament Copou",
                                "pret",
                                85000,
                                "data",
                                date().toString()));
        assertEquals(HttpStatus.CREATED, listing.getStatusCode(), listing.getBody());
        String path = location(listing);
        Integer propertyId = field(get(path), "$.proprietateId");
        assertEquals("Bd. Carol I 40", field(get("/api/proprietati/" + propertyId), "$.adresa"));
        action(path + "/alocare-automata", null);
        action(path + "/activare", null);
        assertEquals("ACTIVA", field(get(path), "$.stare"));
    }

    @Test
    void staffRolesAndReadOnlyRepositoryExportAreEnforced() {
        assertEquals(
                HttpStatus.UNAUTHORIZED,
                send(null, HttpMethod.GET, "/api/oferte", null).getStatusCode());
        assertEquals(
                HttpStatus.FORBIDDEN,
                send("secretara", HttpMethod.POST, "/api/tranzactii", Map.of()).getStatusCode());
        var zones = get("/repository/zone");
        assertFalse(((List<?>) field(zones, "$._embedded.zone")).isEmpty());
        assertFalse(zones.getBody().contains("persistenceId"));
        var catalog = get("/repository");
        assertTrue(catalog.getBody().contains("zone"));
        assertFalse(catalog.getBody().contains("oferte"));
        assertEquals(
                HttpStatus.NOT_FOUND,
                send("manager", HttpMethod.GET, "/repository/oferte", null).getStatusCode());
        assertEquals(
                HttpStatus.FORBIDDEN,
                send("manager", HttpMethod.POST, "/repository/zone", Map.of("numeZona", "Noua"))
                        .getStatusCode());
        assertEquals(
                HttpStatus.FORBIDDEN,
                exchange(
                        "agent",
                        HttpMethod.POST,
                        "/api/oferte/" + sample.ofertaVanzareId() + "/activare",
                        null,
                        false)
                        .getStatusCode());
    }

    @Test
    void rentalWorkflowReturnsFiniteJsonForViewingsProposalsAndContract() {
        int interestId = sample.interesInchiriereId();
        String interest = "/api/interese/" + interestId;
        String viewing = interest + "/vizionari/" + sample.vizionareInchiriereId();
        action(viewing + "/confirmare", null);
        action(
                viewing + "/rezultat",
                Map.of("feedback", "Doreste inchiriere", "nivel", 5, "decizie", "CONTINUA"));
        assertEquals("EFECTUATA", field(get(interest), "$.vizionari[0].stare"));
        assertFalse(get(interest).getBody().contains("\"interes\":"));

        var init =
                send(
                        "agent",
                        HttpMethod.POST,
                        "/api/tranzactii",
                        initiation(interestId, sample.agentInchiriereId()));
        assertEquals(HttpStatus.CREATED, init.getStatusCode(), init.getBody());
        String result = location(init);
        var proposal =
                send(
                        "agent",
                        HttpMethod.POST,
                        result + "/propuneri",
                        Map.of("suma", 400, "parte", "CUMPARATOR", "data", date().toString()));
        assertEquals(HttpStatus.CREATED, proposal.getStatusCode(), proposal.getBody());
        assertEquals("IN_ASTEPTARE", field(get(location(proposal)), "$.stare"));
        action(result + "/propuneri/acceptare", null);

        var draft = send("agent", HttpMethod.POST, result + "/contract", null);
        assertEquals(HttpStatus.CREATED, draft.getStatusCode(), draft.getBody());
        var agreement =
                send(
                        "agent",
                        HttpMethod.PUT,
                        location(draft) + "/conditii",
                        Map.of(
                                "metodaPlata",
                                "TRANSFER_BANCAR",
                                "avans",
                                100,
                                "dataInceput",
                                date().plusDays(2).toString(),
                                "dataSfarsit",
                                date().plusYears(1).toString()));
        assertEquals(HttpStatus.NO_CONTENT, agreement.getStatusCode(), agreement.getBody());
        action(location(draft) + "/negociere", null);
        action(location(draft) + "/acord", null);
        action(location(draft) + "/semnare", Map.of("data", date().plusDays(1).toString()));
        action(result + "/plati/avans", null);
        action(result + "/finalizare", Map.of("data", date().plusDays(2).toString()));
        action(result + "/inchiriere/reziliere", Map.of("motiv", "Acordul partilor"));
        var saved = get(result);
        assertEquals("FINALIZAT", field(saved, "$.stare"));
        assertEquals("REZILIAT", field(saved, "$.contract.stare"));
        assertEquals("ACCEPTATA", field(saved, "$.propuneri[0].stare"));
        assertFalse(saved.getBody().contains("\"rezultat\":"));
        assertEquals(
                Sprint4HttpTest.<Integer>field(saved, "$.id"),
                Sprint4HttpTest.<Integer>field(
                        get("/api/tranzactii/dupa-stare?stare=FINALIZAT"), "$[0].id"));
    }

    @Test
    void onlyOneOfTwoConcurrentHttpReservationsCommits() throws Exception {
        int listingId = sample.ofertaVanzareId();
        int firstAgent = sample.agentVanzareId();
        int secondAgent = extraAgent(7);
        int secondClient =
                clients.inregistreazaClient(
                        "Matei", "Ioana", "0733112211", "ioana@example.test", "Iasi");
        listings.alocaAutomat(listingId);
        listings.activeazaAnunt(listingId);

        int first = eligibleInterest(sample.cumparatorId(), firstAgent, 14);
        int second = eligibleInterest(secondClient, firstAgent, 15);

        // Hold the row temporarily so we can prove both HTTP requests reach PostgreSQL together.
        // Releasing this test lock lets the production lock and business rules decide the winner.
        try (var threads = Executors.newFixedThreadPool(2);
             var blocker = dataSource.getConnection()) {
            blocker.setAutoCommit(false);
            try (var lock =
                         blocker.prepareStatement(
                                 "select 1 from oferte where domain_id = ? for update")) {
                lock.setInt(1, listingId);
                try (var row = lock.executeQuery()) {
                    assertTrue(row.next());
                }
            }
            var attemptA =
                    threads.submit(
                            () ->
                                    send(
                                            "agent",
                                            HttpMethod.POST,
                                            "/api/tranzactii",
                                            initiation(first, firstAgent)));
            var attemptB =
                    threads.submit(
                            () ->
                                    send(
                                            "manager",
                                            HttpMethod.POST,
                                            "/api/tranzactii",
                                            initiation(second, secondAgent)));
            try {
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
                int waiting;
                do {
                    waiting =
                            jdbc.queryForObject(
                                    """
select count(*) from pg_stat_activity
 where datname = current_database() and wait_event_type = 'Lock'
   and query like '%FOR UPDATE OF o%'
""",
                                    Integer.class);
                    if (waiting >= 2) break;
                    Thread.sleep(25);
                } while (System.nanoTime() < deadline);
                assertEquals(2, waiting, "Both reservations must contend for the same row");
            } finally {
                blocker.commit();
            }
            var a = attemptA.get(15, TimeUnit.SECONDS);
            var b = attemptB.get(15, TimeUnit.SECONDS);
            assertEquals(
                    List.of(201, 409),
                    List.of(a.getStatusCode().value(), b.getStatusCode().value()).stream()
                            .sorted()
                            .toList());
            var conflict = a.getStatusCode().value() == 409 ? a : b;
            assertEquals("Oferta nu mai este activa!", field(conflict, "$.detail"));

            var saved = get("/api/tranzactii");
            assertEquals(1, ((List<?>) field(saved, "$")).size());
            int winner = field(saved, "$[0].interesId");
            assertEquals("IN_TRANZACTIE", field(get("/api/interese/" + winner), "$.stare"));
            assertEquals(
                    "ACTIV",
                    field(get("/api/interese/" + (winner == first ? second : first)), "$.stare"));
            assertEquals("REZERVATA", field(get("/api/oferte/" + listingId), "$.stare"));
        }
    }

    private int eligibleInterest(int client, int agent, int hour) {
        int interest =
                clients.inregistreazaInteres(
                        client, sample.ofertaVanzareId(), null, sample.dataReferinta());
        int viewing =
                clients.programeazaVizionare(interest, agent, date().minusDays(1).atTime(hour, 0));
        clients.confirmaVizionare(interest, viewing);
        clients.inregistreazaRezultatVizionare(
                interest, viewing, "Accepta", 5, DecizieClient.CONTINUA);
        return interest;
    }

    private Map<String, Object> initiation(int interest, int agent) {
        return Map.of("interesId", interest, "agentId", agent, "data", date().toString());
    }

    private String location(ResponseEntity<String> response) {
        return Objects.requireNonNull(response.getHeaders().getLocation()).getPath();
    }

    private ResponseEntity<String> get(String path) {
        var response = send("agent", HttpMethod.GET, path, null);
        assertEquals(HttpStatus.OK, response.getStatusCode(), response.getBody());
        return response;
    }

    private void action(String path, Object body) {
        var response = send("agent", HttpMethod.POST, path, body);
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode(), response.getBody());
    }

    private ResponseEntity<String> send(String user, HttpMethod method, String path, Object body) {
        return exchange(user, method, path, body, true);
    }

    private ResponseEntity<String> exchange(
            String user, HttpMethod method, String path, Object body, boolean writeHeader) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(18));
        var http = new RestTemplate(factory);
        http.setErrorHandler(new NoOpResponseErrorHandler());

        var headers = new HttpHeaders();
        if (user != null) {
            String password =
                    "secretara".equals(user) ? "secretary-http-test" : user + "-http-test";
            headers.setBasicAuth(user, password);
        }
        if (writeHeader) headers.set("X-Agency-Request", "1");
        if (body != null) headers.setContentType(MediaType.APPLICATION_JSON);
        return http.exchange(
                "http://127.0.0.1:" + port + path,
                method,
                new HttpEntity<>(body, headers),
                String.class);
    }

    private static <T> T field(ResponseEntity<String> response, String path) {
        return JsonPath.read(response.getBody(), path);
    }
}