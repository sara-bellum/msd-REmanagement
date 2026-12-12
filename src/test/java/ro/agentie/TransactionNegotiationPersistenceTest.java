package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;

class TransactionNegotiationPersistenceTest extends TransactionPersistenceSupport {
    @Test
    void counterofferHistoryAndAcceptedPriceSurviveReload() {
        Integer id = sale(true);
        Integer first =
                service.adaugaPropunere(
                        id,
                        money("78000.25"),
                        ParteNegociere.CUMPARATOR,
                        date(),
                        "Prima propunere");
        Integer second =
                service.adaugaPropunere(
                        id,
                        money("83000.50"),
                        ParteNegociere.PROPRIETAR,
                        date().plusDays(1),
                        "Contraoferta");
        service.acceptaPropunerea(id);
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareRezultat.CONVENIT, r.getStare());
                    amount("83000.50", r.getPretConvenit());
                    assertEquals(2, r.getPropuneri().size());
                    assertEquals(first, r.getPropuneri().getFirst().getId());
                    assertEquals(
                            StarePropunere.CONTRAPROPUSA, r.getPropuneri().getFirst().getStare());
                    PropunerePret p = r.getPropuneri().getLast();
                    assertEquals(second, p.getId());
                    assertEquals(StarePropunere.ACCEPTATA, p.getStare());
                    assertEquals(ParteNegociere.PROPRIETAR, p.getParte());
                    assertEquals(date().plusDays(1), p.getDataPropunere());
                    assertEquals("Contraoferta", p.getObservatii());
                    assertSame(r, p.getRezultat());
                    return null;
                });
        assertThrows(RegulaBusinessException.class, () -> service.acceptaPropunerea(id));
    }

    @Test
    void rejectionAndCancellationKeepHistoryAndReleaseReservation() {
        Integer id = sale(true);
        service.adaugaPropunere(id, money("79000"), ParteNegociere.CUMPARATOR, date(), "");
        service.respingePropunerea(id);
        service.adaugaPropunere(
                id, money("80000"), ParteNegociere.CUMPARATOR, date(), "Noua incercare");
        service.anuleazaTranzactie(id, "Nu ajungem la acord", date().plusDays(1));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareRezultat.ANULAT, r.getStare());
                    assertTrue(
                            r.getPropuneri().stream()
                                    .allMatch(p -> p.getStare() == StarePropunere.RESPINSA));
                    assertEquals(StareOferta.ACTIVA, r.getOferta().getStare());
                    assertEquals(StareInteres.ACTIV, r.getInteres().getStare());
                    return null;
                });
    }

    @Test
    void invalidCounteroffersDoNotConsumePendingProposal() {
        Integer id = sale(false);
        assertThrows(
                RegulaBusinessException.class,
                () ->
                        service.adaugaPropunere(
                                id, BigDecimal.TEN, ParteNegociere.PROPRIETAR, date(), ""));
        service.adaugaPropunere(id, money("78000"), ParteNegociere.CUMPARATOR, date(), "");
        assertThrows(
                RegulaBusinessException.class,
                () ->
                        service.adaugaPropunere(
                                id, BigDecimal.ZERO, ParteNegociere.PROPRIETAR, date(), ""));
        assertThrows(
                RegulaBusinessException.class,
                () ->
                        service.adaugaPropunere(
                                id, money("1.001"), ParteNegociere.PROPRIETAR, date(), ""));
        assertThrows(
                RegulaBusinessException.class,
                () ->
                        service.adaugaPropunere(
                                id, BigDecimal.ONE, ParteNegociere.CUMPARATOR, date(), ""));
        assertThrows(
                RegulaBusinessException.class,
                () ->
                        service.adaugaPropunere(
                                id,
                                BigDecimal.ONE,
                                ParteNegociere.PROPRIETAR,
                                date().minusDays(1),
                                ""));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(1, r.getPropuneri().size());
                    assertEquals(
                            StarePropunere.IN_ASTEPTARE, r.getPropuneri().getFirst().getStare());
                    return null;
                });
    }

    @Test
    void proposalNumberOneIsLocalToEachTransaction() {
        Integer sale = sale(false), rent = rental();
        service.adaugaPropunere(sale, money("80000"), ParteNegociere.CUMPARATOR, date(), "");
        service.adaugaPropunere(rent, money("400"), ParteNegociere.CUMPARATOR, date(), "");
        tx(
                () -> {
                    PropunerePret a = results.getById(sale).getPropuneri().getFirst();
                    PropunerePret b = results.getById(rent).getPropuneri().getFirst();
                    assertEquals(a.getId(), b.getId());
                    assertNotEquals(a.getPersistenceId(), b.getPersistenceId());
                    assertNotEquals(a, b);
                    return null;
                });
    }
}
