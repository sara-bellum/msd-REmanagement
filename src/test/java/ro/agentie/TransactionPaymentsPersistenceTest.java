package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;

class TransactionPaymentsPersistenceTest extends TransactionPersistenceSupport {
    @Test
    void paymentsAndCommissionSharesSurviveCommittedReloads() {
        Integer id = sale(true);
        Integer second = extraAgent(1);
        service.adaugaAgent(id, second);
        sign(id, money("8300"));
        service.stabilesteComisioane(id, money("1500"), money("1500"));
        service.inregistreazaPlataAvans(id);
        service.inregistreazaPlataComisionCumparator(id);
        service.inregistreazaPlataComisionVanzator(id);
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertTrue(r.getContract().isAvansPlatit());
                    assertTrue(r.isComisionCumparatorPlatit());
                    assertTrue(r.isComisionVanzatorPlatit());
                    amount("3000", r.getComisionAgentieTotal());
                    return null;
                });
        assertThrows(
                RegulaBusinessException.class,
                () -> service.stabilesteComisioane(id, BigDecimal.ONE, BigDecimal.ZERO));
        service.finalizeazaTranzactie(id, date().plusDays(2));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    amount("600", r.getComisionAgent(agents.getById(second)));
                    amount("600", r.getComisionAgent(agents.getById(sample.agentVanzareId())));
                    return null;
                });
    }

    @Test
    void invalidPaymentAndCommissionCallsLeaveStoredStateUnchanged() {
        Integer id = sale(false);
        assertThrows(RegulaBusinessException.class, () -> service.inregistreazaPlataAvans(id));
        assertThrows(
                RegulaBusinessException.class,
                () -> service.inregistreazaPlataComisionCumparator(id));
        assertThrows(
                RegulaBusinessException.class,
                () -> service.stabilesteComisioane(id, money("-1"), BigDecimal.ZERO));
        assertThrows(
                RegulaBusinessException.class,
                () -> service.stabilesteComisioane(id, money("0.001"), BigDecimal.ZERO));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    amount("0", r.getComisionCumparator());
                    assertFalse(r.isComisionCumparatorPlatit());
                    assertEquals(StareRezultat.INITIAT, r.getStare());
                    return null;
                });
    }

    @Test
    void fractionalAgentShareRemainderIsNotLostAfterReload() {
        Integer id = sale(false);
        service.adaugaAgent(id, extraAgent(1));
        service.adaugaAgent(id, extraAgent(2));
        sign(id, BigDecimal.ZERO);
        service.stabilesteComisioane(id, BigDecimal.ONE, BigDecimal.ZERO);
        service.inregistreazaPlataComisionCumparator(id);
        service.finalizeazaTranzactie(id, date().plusDays(2));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    BigDecimal sum =
                            r.getParticipanti().stream()
                                    .map(AgentRezultat::calculeazaComisionAgentSimplu)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                    amount("0.40", sum);
                    amount("0.14", r.getComisionAgent(agents.getById(sample.agentVanzareId())));
                    return null;
                });
    }
}
