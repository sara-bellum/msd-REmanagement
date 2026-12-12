package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import ro.agentie.application.*;
import ro.agentie.domain.client.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;
import ro.agentie.infrastructure.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Supplier;

/** Shared fixtures, not a rollback-only test transaction: service calls really commit. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
abstract class TransactionPersistenceSupport {
    @Autowired EntityManager em;
    @Autowired TransactionTemplate transaction;
    @Autowired JdbcTemplate jdbc;
    @Autowired IRealEstateEntityFactory factory;
    @Autowired ITranzactieWorkflowService service;
    @Autowired ListingApplicationService listings;
    @Autowired ClientApplicationService clients;
    @Autowired IRezultatEntityRepository results;
    @Autowired IOfertaEntityRepository offers;
    @Autowired IInteresEntityRepository interests;
    @Autowired ICerereEntityRepository requests;
    @Autowired IAgentEntityRepository agents;
    @Autowired IPersoanaEntityRepository people;
    @Autowired IZonaEntityRepository zones;
    SampleData sample;

    @BeforeEach
    void freshFixtures() {
        // Refuse destructive cleanup on a development/shared database.
        String database = jdbc.queryForObject("select current_database()", String.class);
        assertTrue(database.endsWith("_test"), "Disposable database ending in _test required");
        jdbc.execute(
                "TRUNCATE demo_dataset, propuneri_pret, contracte, agenti_rezultate, rezultate,"
                        + " vizionari, interese, cerere_zone, cereri, imagini_oferte, oferte,"
                        + " proprietati, agent_zone, agenti, persoane, zone CASCADE");
        factory.initDomainServiceEntities();
        sample = factory.getSampleData();
    }

    <T> T tx(Supplier<T> operation) {
        return transaction.execute(
                status -> {
                    // Clear the identity map so assertions cannot pass only due to cached Java
                    // objects.
                    em.clear();
                    T value = operation.get();
                    em.flush();
                    return value;
                });
    }

    LocalDate date() {
        return sample.dataReferinta().plusDays(3);
    }

    static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    static void amount(String expected, BigDecimal actual) {
        assertEquals(0, money(expected).compareTo(actual));
    }

    Integer sale(boolean withRequest) {
        listings.alocaAutomat(sample.ofertaVanzareId());
        listings.activeazaAnunt(sample.ofertaVanzareId());
        Integer interest =
                clients.inregistreazaInteres(
                        sample.cumparatorId(),
                        sample.ofertaVanzareId(),
                        withRequest ? sample.cerereCumparareId() : null,
                        sample.dataReferinta());
        Integer viewing =
                clients.programeazaVizionare(
                        interest,
                        sample.agentVanzareId(),
                        sample.dataReferinta().plusDays(2).atTime(15, 0));
        clients.confirmaVizionare(interest, viewing);
        clients.inregistreazaRezultatVizionare(
                interest, viewing, "Doreste negociere", 4, DecizieClient.CONTINUA);
        return service.initiazaTranzactie(interest, sample.agentVanzareId(), date());
    }

    Integer rental() {
        clients.confirmaVizionare(sample.interesInchiriereId(), sample.vizionareInchiriereId());
        clients.inregistreazaRezultatVizionare(
                sample.interesInchiriereId(),
                sample.vizionareInchiriereId(),
                "Doreste inchiriere",
                5,
                DecizieClient.CONTINUA);
        return service.initiazaTranzactie(
                sample.interesInchiriereId(), sample.agentInchiriereId(), date());
    }

    void agree(Integer id) {
        BigDecimal price =
                tx(
                        () ->
                                results.getById(id).getTipRezultat() == TipRezultat.INCHIRIERE
                                        ? money("400")
                                        : money("80000"));
        service.adaugaPropunere(id, price, ParteNegociere.CUMPARATOR, date(), "Oferta initiala");
        service.acceptaPropunerea(id);
    }

    void sign(Integer id, BigDecimal advance) {
        agree(id);
        service.pregatesteContract(id);
        service.modificaConditiiContract(
                id,
                MetodaPlata.TRANSFER_BANCAR,
                advance,
                "O transa",
                date().plusDays(2),
                date().plusYears(1),
                "Clauze convenite");
        service.trimiteContractLaNegociere(id);
        service.convineContract(id);
        service.semneazaContract(id, date().plusDays(1));
    }

    Integer extraAgent(int index) {
        return tx(
                () -> {
                    Agent agent =
                            new Agent(
                                    people.getNextID(),
                                    "Agent",
                                    "Participant" + index,
                                    "0700000099",
                                    "agent" + index + "@example.test",
                                    date().minusYears(2),
                                    money("3000"));
                    agents.add(agent);
                    return agent.getId();
                });
    }
}
