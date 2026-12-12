package ro.agentie.application;

import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Application entry points shared by the memory and PostgreSQL implementations. */
public interface ITranzactieWorkflowService {
    Integer initiazaTranzactie(Integer interesId, Integer agentId, LocalDate data);

    Integer adaugaPropunere(
            Integer id, BigDecimal suma, ParteNegociere parte, LocalDate data, String observatii);

    void acceptaPropunerea(Integer id);

    void respingePropunerea(Integer id);

    void adaugaAgent(Integer id, Integer agentId);

    Contract pregatesteContract(Integer id);

    void modificaConditiiContract(
            Integer id,
            MetodaPlata metoda,
            BigDecimal avans,
            String grafic,
            LocalDate inceput,
            LocalDate sfarsit,
            String clauze);

    void trimiteContractLaNegociere(Integer id);

    void convineContract(Integer id);

    void semneazaContract(Integer id, LocalDate data);

    void stabilesteComisioane(Integer id, BigDecimal cumparator, BigDecimal vanzator);

    void inregistreazaPlataAvans(Integer id);

    void inregistreazaPlataComisionCumparator(Integer id);

    void inregistreazaPlataComisionVanzator(Integer id);

    void finalizeazaTranzactie(Integer id, LocalDate data);

    void anuleazaTranzactie(Integer id, String motiv, LocalDate data);

    void incheieInchiriere(Integer id);

    void reziliazaInchiriere(Integer id, String motiv);

    Rezultat getRezultat(Integer id);

    List<Rezultat> cautaDupaStare(StareRezultat stare);

    List<Rezultat> cautaDupaAgentResponsabil(Integer agentId);
}
