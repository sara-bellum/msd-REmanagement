package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;

class TransactionParticipantsPersistenceTest extends TransactionPersistenceSupport {
    @Test
    void additionalParticipantsAndWeightsSurviveReload() {
        Integer id = sale(true);
        Integer other = extraAgent(1);
        service.adaugaAgent(id, other);
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(2, r.getParticipanti().size());
                    for (AgentRezultat p : r.getParticipanti()) {
                        assertSame(r, p.getRezultat());
                        amount("0.5", p.getPondereParticipare());
                        assertEquals("1/2", p.getDescrierePondere());
                    }
                    assertEquals(other, r.getParticipanti().getLast().getAgent().getId());
                    return null;
                });
        assertThrows(RegulaBusinessException.class, () -> service.adaugaAgent(id, other));
        // The JPA repository rejects this non-agent person before participation rules run.
        var rejected =
                assertThrows(
                        org.springframework.dao.InvalidDataAccessApiUsageException.class,
                        () -> service.adaugaAgent(id, sample.proprietarId()));
        assertInstanceOf(RegulaBusinessException.class, rejected.getCause());
        tx(
                () -> {
                    assertEquals(2, results.getById(id).getParticipanti().size());
                    return null;
                });
    }

    @Test
    void maximumFourParticipantsAndChangesFreezeAfterSigning() {
        Integer id = sale(false);
        for (int i = 0; i < 3; i++) service.adaugaAgent(id, extraAgent(i));
        Integer fifth = extraAgent(4);
        assertThrows(RegulaBusinessException.class, () -> service.adaugaAgent(id, fifth));
        tx(
                () -> {
                    assertEquals(4, results.getById(id).getParticipanti().size());
                    return null;
                });
        sign(id, BigDecimal.ZERO);
        assertThrows(RegulaBusinessException.class, () -> service.adaugaAgent(id, fifth));
        tx(
                () -> {
                    assertEquals(4, results.getById(id).getParticipanti().size());
                    return null;
                });
    }
}
