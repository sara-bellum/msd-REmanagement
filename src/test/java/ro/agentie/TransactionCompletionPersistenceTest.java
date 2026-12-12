package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;

class TransactionCompletionPersistenceTest extends TransactionPersistenceSupport {
    @Test
    void saleCompletionCommitsAllRelatedStatesAndDate() {
        Integer id = sale(true);
        sign(id, BigDecimal.ZERO);
        service.finalizeazaTranzactie(id, date().plusDays(2));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareRezultat.FINALIZAT, r.getStare());
                    assertEquals(date().plusDays(2), r.getDataFinalizare());
                    assertEquals(StareContract.FINALIZAT, r.getContract().getStare());
                    assertEquals(StareOferta.VANDUTA, r.getOferta().getStare());
                    assertEquals(StareInteres.FINALIZAT, r.getInteres().getStare());
                    assertEquals(StareCerere.SATISFACUTA, r.getInteres().getCerere().getStare());
                    return null;
                });
        assertThrows(
                RegulaBusinessException.class,
                () -> service.finalizeazaTranzactie(id, date().plusDays(2)));
    }

    @Test
    void requestlessSaleAlsoCompletesWithZeroFinancialObligations() {
        Integer id = sale(false);
        sign(id, BigDecimal.ZERO);
        service.finalizeazaTranzactie(id, date().plusDays(2));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertNull(r.getInteres().getCerere());
                    assertTrue(r.comisioanePlatite());
                    assertEquals(StareRezultat.FINALIZAT, r.getStare());
                    return null;
                });
    }

    @Test
    void unsignedOrUnpaidTransactionCannotPartiallyComplete() {
        Integer id = sale(true);
        assertThrows(
                RegulaBusinessException.class, () -> service.finalizeazaTranzactie(id, date()));
        sign(id, money("1000"));
        service.stabilesteComisioane(id, BigDecimal.TEN, BigDecimal.TEN);
        assertThrows(
                RegulaBusinessException.class,
                () -> service.finalizeazaTranzactie(id, date().plusDays(2)));
        service.inregistreazaPlataAvans(id);
        assertThrows(
                RegulaBusinessException.class,
                () -> service.finalizeazaTranzactie(id, date().plusDays(2)));
        service.inregistreazaPlataComisionCumparator(id);
        assertThrows(
                RegulaBusinessException.class,
                () -> service.finalizeazaTranzactie(id, date().plusDays(2)));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareRezultat.SEMNAT, r.getStare());
                    assertEquals(StareOferta.REZERVATA, r.getOferta().getStare());
                    assertEquals(StareInteres.IN_TRANZACTIE, r.getInteres().getStare());
                    assertEquals(StareCerere.ACTIVA, r.getInteres().getCerere().getStare());
                    assertNull(r.getDataFinalizare());
                    return null;
                });
    }

    @Test
    void sqlFailureDuringCompletionRollsBackEveryAggregate() {
        Integer id = sale(true);
        sign(id, BigDecimal.ZERO);
        // Existing requests are ACTIVA, so installing this constraint succeeds; the use case fails
        // on UPDATE.
        jdbc.execute(
                "ALTER TABLE cereri ADD CONSTRAINT simulated_completion_failure CHECK (stare <>"
                        + " 'SATISFACUTA')");
        try {
            assertThrows(
                    RuntimeException.class,
                    () -> service.finalizeazaTranzactie(id, date().plusDays(2)));
        } finally {
            jdbc.execute("ALTER TABLE cereri DROP CONSTRAINT simulated_completion_failure");
        }
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareRezultat.SEMNAT, r.getStare());
                    assertEquals(StareContract.SEMNAT, r.getContract().getStare());
                    assertEquals(StareOferta.REZERVATA, r.getOferta().getStare());
                    r.getOferta().verificaRezervare(id);
                    assertEquals(StareInteres.IN_TRANZACTIE, r.getInteres().getStare());
                    assertEquals(StareCerere.ACTIVA, r.getInteres().getCerere().getStare());
                    assertNull(r.getDataFinalizare());
                    return null;
                });
    }

    @Test
    void transactionDateCannotPrecedeCompletedViewing() {
        Integer id = sale(false);
        service.anuleazaTranzactie(id, "Reincercare", date());
        Integer interest = tx(() -> results.getById(id).getInteres().getId());
        assertThrows(
                RegulaBusinessException.class,
                () ->
                        service.initiazaTranzactie(
                                interest,
                                sample.agentVanzareId(),
                                sample.dataReferinta().plusDays(1)));
        tx(
                () -> {
                    assertEquals(
                            StareOferta.ACTIVA,
                            offers.getById(sample.ofertaVanzareId()).getStare());
                    return null;
                });
    }

    @Test
    void explicitImageOrderSurvivesReload() {
        Integer image =
                tx(
                        () -> {
                            Oferta o = offers.getById(sample.ofertaVanzareId());
                            Integer local =
                                    o.adaugaImagine(
                                                    "https://example.test/second.jpg",
                                                    "Dormitor",
                                                    date())
                                            .getId();
                            o.seteazaOrdineImagine(local, 0);
                            return local;
                        });
        tx(
                () -> {
                    assertEquals(
                            image,
                            offers.getById(sample.ofertaVanzareId())
                                    .getImagini()
                                    .getFirst()
                                    .getId());
                    return null;
                });
    }
}
