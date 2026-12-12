package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;

class RentalLifecyclePersistenceTest extends TransactionPersistenceSupport {
    private Integer completedRental() {
        Integer id = rental();
        sign(id, BigDecimal.ZERO);
        service.finalizeazaTranzactie(id, date().plusDays(2));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareOferta.INCHIRIATA, r.getOferta().getStare());
                    assertEquals(StareContract.ACTIV, r.getContract().getStare());
                    return null;
                });
        return id;
    }

    @Test
    void rentalClosurePersistsWithoutRewritingHistoricalListing() {
        Integer id = completedRental();
        service.incheieInchiriere(id);
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareContract.FINALIZAT, r.getContract().getStare());
                    assertEquals(StareRezultat.FINALIZAT, r.getStare());
                    assertEquals(StareOferta.INCHIRIATA, r.getOferta().getStare());
                    return null;
                });
        assertThrows(RegulaBusinessException.class, () -> service.incheieInchiriere(id));
    }

    @Test
    void earlyTerminationStoresReasonAndRejectsBlankOrRepeatedCalls() {
        Integer id = completedRental();
        assertThrows(RegulaBusinessException.class, () -> service.reziliazaInchiriere(id, "  "));
        tx(
                () -> {
                    assertEquals(StareContract.ACTIV, results.getById(id).getContract().getStare());
                    return null;
                });
        service.reziliazaInchiriere(id, "Mutare in alt oras");
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareContract.REZILIAT, r.getContract().getStare());
                    assertEquals("Mutare in alt oras", r.getContract().getMotivReziliere());
                    assertEquals(StareOferta.INCHIRIATA, r.getOferta().getStare());
                    return null;
                });
        assertThrows(
                RegulaBusinessException.class, () -> service.reziliazaInchiriere(id, "Din nou"));
    }

    @Test
    void onlyFinalizedRentalsAcceptRentalLifecycleOperations() {
        Integer rent = rental();
        assertThrows(RegulaBusinessException.class, () -> service.incheieInchiriere(rent));
        assertThrows(
                RegulaBusinessException.class,
                () -> service.reziliazaInchiriere(rent, "Renuntare"));
        Integer sale = sale(false);
        sign(sale, BigDecimal.ZERO);
        service.finalizeazaTranzactie(sale, date().plusDays(2));
        assertThrows(RegulaBusinessException.class, () -> service.incheieInchiriere(sale));
        assertThrows(
                RegulaBusinessException.class,
                () -> service.reziliazaInchiriere(sale, "Renuntare"));
    }
}
