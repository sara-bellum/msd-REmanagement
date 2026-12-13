package ro.agentie.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import ro.agentie.api.ApiViews.RezultatView;
import ro.agentie.application.*;
import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
@Profile("!memory")
public class TransactionWorkflowController {
    private final ITranzactieWorkflowService transactions;

    public TransactionWorkflowController(ITranzactieWorkflowService transactions) {
        this.transactions = transactions;
    }

    public record Initiation(
            @NotNull @Positive Integer interesId,
            @NotNull @Positive Integer agentId,
            @NotNull LocalDate data) {}

    public record Proposal(
            @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal suma,
            @NotNull ParteNegociere parte,
            @NotNull LocalDate data,
            @Size(max = 2000) String observatii) {}

    public record Participant(@NotNull @Positive Integer agentId) {}

    public record ContractTerms(
            @NotNull MetodaPlata metodaPlata,
            @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal avans,
            @Size(max = 2000) String graficPlati,
            LocalDate dataInceput,
            LocalDate dataSfarsit,
            @Size(max = 2000) String clauze) {}

    public record DateInput(@NotNull LocalDate data) {}

    public record Cancellation(@NotBlank @Size(max = 255) String motiv, @NotNull LocalDate data) {}

    public record Termination(@NotBlank @Size(max = 2000) String motiv) {}

    public record Commissions(
            @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal cumparator,
            @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal vanzator) {}

    @PostMapping("/tranzactii")
    public ResponseEntity<ApiCreated> initiazaTranzactie(@Valid @RequestBody Initiation request) {
        Integer created =
                transactions.initiazaTranzactie(
                        request.interesId(), request.agentId(), request.data());
        return ApiCreated.at("/api/tranzactii/" + created, created);
    }

    @PostMapping("/tranzactii/{id}/propuneri")
    public ResponseEntity<ApiCreated> adaugaPropunere(
            @PathVariable Integer id, @Valid @RequestBody Proposal request) {
        Integer created =
                transactions.adaugaPropunere(
                        id, request.suma(), request.parte(), request.data(), request.observatii());
        return ApiCreated.at("/api/tranzactii/" + id + "/propuneri/" + created, created);
    }

    @PostMapping("/tranzactii/{id}/propuneri/acceptare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void acceptaPropunerea(@PathVariable Integer id) {
        transactions.acceptaPropunerea(id);
    }

    @PostMapping("/tranzactii/{id}/propuneri/respingere")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void respingePropunerea(@PathVariable Integer id) {
        transactions.respingePropunerea(id);
    }

    @PostMapping("/tranzactii/{id}/participanti")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adaugaAgent(@PathVariable Integer id, @Valid @RequestBody Participant request) {
        transactions.adaugaAgent(id, request.agentId());
    }

    @PutMapping("/tranzactii/{id}/contract/conditii")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void modificaConditiiContract(
            @PathVariable Integer id, @Valid @RequestBody ContractTerms request) {
        transactions.modificaConditiiContract(
                id,
                request.metodaPlata(),
                request.avans(),
                request.graficPlati(),
                request.dataInceput(),
                request.dataSfarsit(),
                request.clauze());
    }

    @PostMapping("/tranzactii/{id}/contract/negociere")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void trimiteContractLaNegociere(@PathVariable Integer id) {
        transactions.trimiteContractLaNegociere(id);
    }

    @PostMapping("/tranzactii/{id}/contract/acord")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void convineContract(@PathVariable Integer id) {
        transactions.convineContract(id);
    }

    @PostMapping("/tranzactii/{id}/contract/semnare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void semneazaContract(@PathVariable Integer id, @Valid @RequestBody DateInput request) {
        transactions.semneazaContract(id, request.data());
    }

    @PutMapping("/tranzactii/{id}/comisioane")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void stabilesteComisioane(
            @PathVariable Integer id, @Valid @RequestBody Commissions request) {
        transactions.stabilesteComisioane(id, request.cumparator(), request.vanzator());
    }

    @PostMapping("/tranzactii/{id}/plati/avans")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inregistreazaPlataAvans(@PathVariable Integer id) {
        transactions.inregistreazaPlataAvans(id);
    }

    @PostMapping("/tranzactii/{id}/plati/comision-cumparator")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inregistreazaPlataComisionCumparator(@PathVariable Integer id) {
        transactions.inregistreazaPlataComisionCumparator(id);
    }

    @PostMapping("/tranzactii/{id}/plati/comision-vanzator")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inregistreazaPlataComisionVanzator(@PathVariable Integer id) {
        transactions.inregistreazaPlataComisionVanzator(id);
    }

    @PostMapping("/tranzactii/{id}/finalizare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void finalizeazaTranzactie(
            @PathVariable Integer id, @Valid @RequestBody DateInput request) {
        transactions.finalizeazaTranzactie(id, request.data());
    }

    @PostMapping("/tranzactii/{id}/anulare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void anuleazaTranzactie(
            @PathVariable Integer id, @Valid @RequestBody Cancellation request) {
        transactions.anuleazaTranzactie(id, request.motiv(), request.data());
    }

    @PostMapping("/tranzactii/{id}/inchiriere/incheiere")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void incheieInchiriere(@PathVariable Integer id) {
        transactions.incheieInchiriere(id);
    }

    @PostMapping("/tranzactii/{id}/inchiriere/reziliere")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reziliazaInchiriere(
            @PathVariable Integer id, @Valid @RequestBody Termination request) {
        transactions.reziliazaInchiriere(id, request.motiv());
    }

    @PostMapping("/tranzactii/{id}/contract")
    public ResponseEntity<ApiCreated> pregatesteContract(@PathVariable Integer id) {
        Integer created = transactions.pregatesteContract(id).getId();
        return ApiCreated.at("/api/tranzactii/" + id + "/contract", created);
    }

    @GetMapping("/tranzactii/dupa-stare")
    @Transactional(readOnly = true)
    public List<RezultatView> cautaDupaStare(@RequestParam StareRezultat stare) {
        return transactions.cautaDupaStare(stare).stream().map(RezultatView::from).toList();
    }

    @GetMapping("/tranzactii/dupa-agent")
    @Transactional(readOnly = true)
    public List<RezultatView> cautaDupaAgent(@RequestParam Integer agentId) {
        return transactions.cautaDupaAgentResponsabil(agentId).stream()
                .map(RezultatView::from)
                .toList();
    }
}
