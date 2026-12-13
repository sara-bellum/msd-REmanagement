package ro.agentie.api;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import ro.agentie.api.ApiViews.*;
import ro.agentie.infrastructure.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@Profile("!memory")
// Convert to DTOs here while the read transaction can still load aggregate children.
@Transactional(readOnly = true)
public class ResourceController {
    private final IPersoanaEntityRepository persoane;
    private final IZonaEntityRepository zone;
    private final IProprietateEntityRepository proprietati;
    private final IOfertaEntityRepository oferte;
    private final ICerereEntityRepository cereri;
    private final IInteresEntityRepository interese;
    private final IRezultatEntityRepository tranzactii;

    public ResourceController(
            IPersoanaEntityRepository persoane,
            IZonaEntityRepository zone,
            IProprietateEntityRepository proprietati,
            IOfertaEntityRepository oferte,
            ICerereEntityRepository cereri,
            IInteresEntityRepository interese,
            IRezultatEntityRepository tranzactii) {
        this.persoane = persoane;
        this.zone = zone;
        this.proprietati = proprietati;
        this.oferte = oferte;
        this.cereri = cereri;
        this.interese = interese;
        this.tranzactii = tranzactii;
    }

    @GetMapping("/persoane")
    public List<PersoanaView> persoane() {
        return persoane.toCollection().stream().map(PersoanaView::from).toList();
    }

    @GetMapping("/persoane/{id}")
    public PersoanaView persoana(@PathVariable Integer id) {
        return PersoanaView.from(require(persoane.findById(id)));
    }

    @GetMapping("/zone")
    public List<ZonaView> zone() {
        return zone.toCollection().stream().map(ZonaView::from).toList();
    }

    @GetMapping("/zone/{id}")
    public ZonaView zona(@PathVariable Integer id) {
        return ZonaView.from(require(zone.findById(id)));
    }

    @GetMapping("/proprietati")
    public List<ProprietateView> proprietati() {
        return proprietati.toCollection().stream().map(ProprietateView::from).toList();
    }

    @GetMapping("/proprietati/{id}")
    public ProprietateView proprietate(@PathVariable Integer id) {
        return ProprietateView.from(require(proprietati.findById(id)));
    }

    @GetMapping("/oferte")
    public List<OfertaView> oferte() {
        return oferte.toCollection().stream().map(OfertaView::from).toList();
    }

    @GetMapping("/oferte/{id}")
    public OfertaView oferta(@PathVariable Integer id) {
        return OfertaView.from(require(oferte.findById(id)));
    }

    @GetMapping("/cereri")
    public List<CerereView> cereri() {
        return cereri.toCollection().stream().map(CerereView::from).toList();
    }

    @GetMapping("/cereri/{id}")
    public CerereView cerere(@PathVariable Integer id) {
        return CerereView.from(require(cereri.findById(id)));
    }

    @GetMapping("/interese")
    public List<InteresView> interese() {
        return interese.toCollection().stream().map(InteresView::from).toList();
    }

    @GetMapping("/interese/{id}")
    public InteresView interes(@PathVariable Integer id) {
        return InteresView.from(require(interese.findById(id)));
    }

    @GetMapping("/tranzactii")
    public List<RezultatView> tranzactii() {
        return tranzactii.toCollection().stream().map(RezultatView::from).toList();
    }

    @GetMapping("/tranzactii/{id}")
    public RezultatView rezultat(@PathVariable Integer id) {
        return RezultatView.from(require(tranzactii.findById(id)));
    }

    @GetMapping("/interese/{id}/vizionari/{vizionareId}")
    public VizionareView vizionare(@PathVariable Integer id, @PathVariable Integer vizionareId) {
        return VizionareView.from(
                require(
                        require(interese.findById(id)).getVizionari().stream()
                                .filter(item -> item.getId().equals(vizionareId))
                                .findFirst()));
    }

    @GetMapping("/tranzactii/{id}/propuneri/{propunereId}")
    public PropunerePretView propunere(
            @PathVariable Integer id, @PathVariable Integer propunereId) {
        return PropunerePretView.from(
                require(
                        require(tranzactii.findById(id)).getPropuneri().stream()
                                .filter(item -> item.getId().equals(propunereId))
                                .findFirst()));
    }

    @GetMapping("/tranzactii/{id}/contract")
    public ContractView contract(@PathVariable Integer id) {
        var result = require(tranzactii.findById(id));
        return ContractView.from(require(Optional.ofNullable(result.getContract())));
    }

    private static <T> T require(Optional<T> match) {
        return match.orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resursa nu exista."));
    }
}