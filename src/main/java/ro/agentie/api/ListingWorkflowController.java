package ro.agentie.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import ro.agentie.application.*;
import ro.agentie.domain.listing.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api")
@Profile("!memory")
public class ListingWorkflowController {
    private final ListingApplicationService listings;

    public ListingWorkflowController(ListingApplicationService listings) {
        this.listings = listings;
    }

    public record NewListing(
            @NotNull @Positive Integer proprietateId,
            @NotNull TipOferta tip,
            @NotBlank @Size(max = 255) String descriere,
            @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal pret,
            @NotNull LocalDate data) {}

    public record NewProperty(
            @NotNull @Positive Integer proprietarId,
            @NotNull @Positive Integer zonaId,
            @NotNull TipProprietate tip,
            @NotBlank @Size(max = 255) String adresa,
            @NotNull @Positive BigDecimal suprafata,
            @PositiveOrZero int camere,
            int etaj,
            @Size(max = 255) String facilitati,
            @Size(max = 255) String descriere) {}

    public record ListingWithProperty(
            @Valid @NotNull NewProperty proprietate,
            @NotNull TipOferta tip,
            @NotBlank @Size(max = 255) String descriere,
            @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal pret,
            @NotNull LocalDate data) {}

    public record Assignment(@NotNull @Positive Integer agentId) {}

    @PostMapping("/oferte")
    public ResponseEntity<ApiCreated> creeazaAnunt(@Valid @RequestBody NewListing request) {
        Integer created =
                listings.creeazaAnunt(
                        request.proprietateId(),
                        request.tip(),
                        request.descriere(),
                        request.pret(),
                        request.data());
        return ApiCreated.at("/api/oferte/" + created, created);
    }

    @PostMapping("/oferte/cu-proprietate")
    public ResponseEntity<ApiCreated> creeazaAnuntCuProprietate(
            @Valid @RequestBody ListingWithProperty request) {
        NewProperty property = request.proprietate();
        // The application service saves the property and listing in one transaction.
        Integer id =
                listings.creeazaAnuntCuProprietate(
                        new CreareAnuntCommand(
                                property.proprietarId(),
                                property.zonaId(),
                                property.tip(),
                                property.adresa(),
                                property.suprafata(),
                                property.camere(),
                                property.etaj(),
                                property.facilitati(),
                                property.descriere(),
                                request.tip(),
                                request.descriere(),
                                request.pret(),
                                request.data()));
        return ApiCreated.at("/api/oferte/" + id, id);
    }

    @PostMapping("/proprietati")
    public ResponseEntity<ApiCreated> inregistreazaProprietate(
            @Valid @RequestBody NewProperty request) {
        Integer created =
                listings.inregistreazaProprietate(
                        request.proprietarId(),
                        request.zonaId(),
                        request.tip(),
                        request.adresa(),
                        request.suprafata(),
                        request.camere(),
                        request.etaj(),
                        request.facilitati(),
                        request.descriere());
        return ApiCreated.at("/api/proprietati/" + created, created);
    }

    @PostMapping("/oferte/{id}/alocare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void alocaAnunt(@PathVariable Integer id, @Valid @RequestBody Assignment request) {
        listings.alocaAnunt(id, request.agentId());
    }

    @PostMapping("/oferte/{id}/alocare-automata")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void alocaAutomat(@PathVariable Integer id) {
        listings.alocaAutomat(id);
    }

    @PostMapping("/oferte/{id}/activare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activeazaAnunt(@PathVariable Integer id) {
        listings.activeazaAnunt(id);
    }

    @PostMapping("/oferte/{id}/arhivare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void arhiveazaAnunt(@PathVariable Integer id) {
        listings.arhiveazaAnunt(id);
    }
}