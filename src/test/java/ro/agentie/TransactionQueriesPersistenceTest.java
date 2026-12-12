package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;

class TransactionQueriesPersistenceTest extends TransactionPersistenceSupport {
    @Test
    void filtersByStateAndResponsibleAgentWithDeterministicOrder() {
        Integer a = sale(false), b = rental();
        assertEquals(
                java.util.List.of(a, b),
                service.cautaDupaStare(StareRezultat.INITIAT).stream()
                        .map(Rezultat::getId)
                        .toList());
        service.anuleazaTranzactie(a, "Retragere", date());
        assertEquals(
                java.util.List.of(a),
                service.cautaDupaStare(StareRezultat.ANULAT).stream()
                        .map(Rezultat::getId)
                        .toList());
        assertEquals(
                java.util.List.of(b),
                service.cautaDupaStare(StareRezultat.INITIAT).stream()
                        .map(Rezultat::getId)
                        .toList());
        assertEquals(
                java.util.List.of(a),
                service.cautaDupaAgentResponsabil(sample.agentVanzareId()).stream()
                        .map(Rezultat::getId)
                        .toList());
        assertEquals(
                java.util.List.of(b),
                service.cautaDupaAgentResponsabil(sample.agentInchiriereId()).stream()
                        .map(Rezultat::getId)
                        .toList());
        assertTrue(service.cautaDupaStare(StareRezultat.FINALIZAT).isEmpty());
        assertTrue(service.cautaDupaAgentResponsabil(-1).isEmpty());
    }
}
