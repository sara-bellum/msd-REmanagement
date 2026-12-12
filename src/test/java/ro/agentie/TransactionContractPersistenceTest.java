package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;

class TransactionContractPersistenceTest extends TransactionPersistenceSupport {
    @Test
    void contractTermsNegotiationAndSigningSurviveReload() {
        Integer id = sale(true);
        assertThrows(RegulaBusinessException.class, () -> service.pregatesteContract(id));
        agree(id);
        service.pregatesteContract(id);
        assertThrows(RegulaBusinessException.class, () -> service.pregatesteContract(id));
        assertThrows(RegulaBusinessException.class, () -> service.semneazaContract(id, date()));
        assertThrows(RegulaBusinessException.class, () -> service.convineContract(id));
        service.modificaConditiiContract(
                id,
                MetodaPlata.CREDIT_IPOTECAR,
                money("8300.50"),
                "Avans si credit",
                null,
                null,
                "Predare la semnare");
        service.trimiteContractLaNegociere(id);
        tx(
                () -> {
                    assertEquals(
                            StareContract.IN_NEGOCIERE,
                            results.getById(id).getContract().getStare());
                    return null;
                });
        service.convineContract(id);
        service.semneazaContract(id, date().plusDays(1));
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    Contract c = r.getContract();
                    assertSame(r, c.getRezultat());
                    assertEquals(StareRezultat.SEMNAT, r.getStare());
                    assertEquals(StareContract.SEMNAT, c.getStare());
                    assertEquals(TipRezultat.VANZARE, c.getTipContract());
                    assertEquals(MetodaPlata.CREDIT_IPOTECAR, c.getMetodaPlata());
                    amount("80000", c.getPretNegociat());
                    amount("8300.50", c.getAvans());
                    assertEquals("Avans si credit", c.getGraficPlati());
                    assertEquals("Predare la semnare", c.getClauze());
                    assertEquals(date().plusDays(1), c.getDataSemnare());
                    return null;
                });
        assertThrows(
                RegulaBusinessException.class,
                () -> service.anuleazaTranzactie(id, "Renuntare", date().plusDays(2)));
    }

    @Test
    void rentalDatesAreValidatedAndStored() {
        Integer id = rental();
        agree(id);
        service.pregatesteContract(id);
        assertThrows(
                RegulaBusinessException.class,
                () ->
                        service.modificaConditiiContract(
                                id, MetodaPlata.NUMERAR, BigDecimal.ZERO, "", date(), date(), ""));
        assertThrows(
                RegulaBusinessException.class,
                () ->
                        service.modificaConditiiContract(
                                id,
                                MetodaPlata.NUMERAR,
                                money("0.001"),
                                "",
                                date(),
                                date().plusMonths(1),
                                ""));
        service.modificaConditiiContract(
                id,
                MetodaPlata.TRANSFER_BANCAR,
                money("400"),
                "Lunar",
                date().plusDays(2),
                date().plusYears(1),
                "Fara animale");
        service.convineContract(id);
        service.semneazaContract(id, date().plusDays(1));
        tx(
                () -> {
                    Contract c = results.getById(id).getContract();
                    assertEquals(StareContract.ACTIV, c.getStare());
                    assertEquals(date().plusDays(2), c.getDataInceput());
                    assertEquals(date().plusYears(1), c.getDataSfarsit());
                    return null;
                });
    }

    @Test
    void cancellationPersistsDraftContractTerminationAndRelease() {
        Integer id = sale(false);
        agree(id);
        service.pregatesteContract(id);
        service.anuleazaTranzactie(id, "Clientul retrage acordul", date());
        tx(
                () -> {
                    Rezultat r = results.getById(id);
                    assertEquals(StareRezultat.ANULAT, r.getStare());
                    assertEquals(StareContract.REZILIAT, r.getContract().getStare());
                    assertEquals("Clientul retrage acordul", r.getContract().getMotivReziliere());
                    assertEquals(StareOferta.ACTIVA, r.getOferta().getStare());
                    return null;
                });
    }
}
