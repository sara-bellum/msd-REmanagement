package ro.agentie.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import ro.agentie.api.ApiViews.OfertaView;
import ro.agentie.application.*;
import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.infrastructure.IZonaEntityRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@Profile("!memory")
public class ClientWorkflowController {
    private final ClientApplicationService clients;
    private final IZonaEntityRepository zones;

    public ClientWorkflowController(ClientApplicationService clients, IZonaEntityRepository zones) {
        this.clients = clients;
        this.zones = zones;
    }

    public record NewClient(
            @NotBlank @Size(max = 255) String nume,
            @NotBlank @Size(max = 255) String prenume,
            @NotBlank @Size(max = 255) String telefon,
            @NotBlank @Email @Size(max = 255) String email,
            @Size(max = 255) String adresa) {}

    public record NewRequest(
            @NotNull @Positive Integer clientId,
            @NotNull TipCerere tip,
            @NotNull TipProprietate tipProprietate,
            @NotNull @PositiveOrZero BigDecimal bugetMin,
            @NotNull @Positive BigDecimal bugetMax,
            @Positive BigDecimal suprafata,
            @PositiveOrZero int camere,
            @NotNull LocalDate data) {}

    public record PreferredZone(@NotNull @Positive Integer zonaId, @Positive int prioritate) {}

    public record NewInterest(
            @NotNull @Positive Integer clientId,
            @NotNull @Positive Integer ofertaId,
            @Positive Integer cerereId,
            @NotNull LocalDate data) {}

    public record NewViewing(@NotNull @Positive Integer agentId, @NotNull LocalDateTime dataOra) {}

    public record ViewingTime(@NotNull LocalDateTime dataOra) {}

    public record Reason(@NotBlank @Size(max = 255) String motiv) {}

    public record Feedback(
            @NotBlank @Size(max = 255) String feedback,
            @Min(1) @Max(5) int nivel,
            @NotNull DecizieClient decizie) {}

    @PostMapping("/persoane")
    public ResponseEntity<ApiCreated> inregistreazaClient(@Valid @RequestBody NewClient request) {
        Integer created =
                clients.inregistreazaClient(
                        request.nume(),
                        request.prenume(),
                        request.telefon(),
                        request.email(),
                        request.adresa());
        return ApiCreated.at("/api/persoane/" + created, created);
    }

    @PostMapping("/cereri")
    public ResponseEntity<ApiCreated> inregistreazaCerere(@Valid @RequestBody NewRequest request) {
        Integer created =
                clients.inregistreazaCerere(
                        request.clientId(),
                        request.tip(),
                        request.tipProprietate(),
                        request.bugetMin(),
                        request.bugetMax(),
                        request.suprafata(),
                        request.camere(),
                        request.data());
        return ApiCreated.at("/api/cereri/" + created, created);
    }

    @PostMapping("/cereri/{id}/zone")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adaugaZonaPreferata(
            @PathVariable Integer id, @Valid @RequestBody PreferredZone request) {
        clients.adaugaZonaPreferata(
                id,
                zones.findById(request.zonaId())
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Zona nu exista.")),
                request.prioritate());
    }

    @PostMapping("/cereri/{id}/activare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activeazaCerere(@PathVariable Integer id) {
        clients.activeazaCerere(id);
    }

    @PostMapping("/cereri/{id}/anulare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void anuleazaCerere(@PathVariable Integer id) {
        clients.anuleazaCerere(id);
    }

    @PostMapping("/interese")
    public ResponseEntity<ApiCreated> inregistreazaInteres(
            @Valid @RequestBody NewInterest request) {
        Integer created =
                clients.inregistreazaInteres(
                        request.clientId(), request.ofertaId(), request.cerereId(), request.data());
        return ApiCreated.at("/api/interese/" + created, created);
    }

    @PostMapping("/interese/{id}/vizionari")
    public ResponseEntity<ApiCreated> programeazaVizionare(
            @PathVariable Integer id, @Valid @RequestBody NewViewing request) {
        Integer created = clients.programeazaVizionare(id, request.agentId(), request.dataOra());
        return ApiCreated.at("/api/interese/" + id + "/vizionari/" + created, created);
    }

    @PostMapping("/interese/{id}/vizionari/{viewingId}/confirmare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmaVizionare(@PathVariable Integer id, @PathVariable Integer viewingId) {
        clients.confirmaVizionare(id, viewingId);
    }

    @PostMapping("/interese/{id}/vizionari/{viewingId}/reprogramare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reprogrameazaVizionare(
            @PathVariable Integer id,
            @PathVariable Integer viewingId,
            @Valid @RequestBody ViewingTime request) {
        clients.reprogrameazaVizionare(id, viewingId, request.dataOra());
    }

    @PostMapping("/interese/{id}/vizionari/{viewingId}/anulare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void anuleazaVizionare(
            @PathVariable Integer id,
            @PathVariable Integer viewingId,
            @Valid @RequestBody Reason request) {
        clients.anuleazaVizionare(id, viewingId, request.motiv());
    }

    @PostMapping("/interese/{id}/vizionari/{viewingId}/neprezentare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcheazaNeprezentare(@PathVariable Integer id, @PathVariable Integer viewingId) {
        clients.marcheazaNeprezentare(id, viewingId);
    }

    @PostMapping("/interese/{id}/vizionari/{viewingId}/rezultat")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inregistreazaRezultatVizionare(
            @PathVariable Integer id,
            @PathVariable Integer viewingId,
            @Valid @RequestBody Feedback request) {
        clients.inregistreazaRezultatVizionare(
                id, viewingId, request.feedback(), request.nivel(), request.decizie());
    }

    @GetMapping("/cereri/{id}/oferte-potrivite")
    @Transactional(readOnly = true)
    public List<OfertaView> cautaOferte(@PathVariable Integer id) {
        return clients.cautaOferte(id).stream().map(OfertaView::from).toList();
    }
}