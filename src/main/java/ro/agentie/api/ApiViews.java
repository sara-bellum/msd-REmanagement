package ro.agentie.api;
import com.fasterxml.jackson.annotation.JsonProperty;

import ro.agentie.domain.client.*;
import ro.agentie.domain.listing.*;
import ro.agentie.domain.shared.*;
import ro.agentie.domain.transaction.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Children travel with their aggregate. Links to other aggregates use business IDs,
// which keeps the response finite and avoids exposing Hibernate proxies.
public final class ApiViews {
    private ApiViews() {}

    public record PersoanaView(
            @JsonProperty("id") Integer id,
            String nume,
            String prenume,
            TipPersoana tip,
            String telefon,
            String email,
            String adresa) {
        static PersoanaView from(Persoana entity) {
            return new PersoanaView(
                    entity.getId(),
                    entity.getNume(),
                    entity.getPrenume(),
                    entity.getTipPersoana(),
                    entity.getTelefon(),
                    entity.getEmail(),
                    entity.getAdresa());
        }
    }

    public record ZonaView(
            @JsonProperty("id") Integer id, String nume, String localitate, String judet) {
        static ZonaView from(Zona entity) {
            return new ZonaView(
                    entity.getId(),
                    entity.getNumeZona(),
                    entity.getLocalitate(),
                    entity.getJudet());
        }
    }

    public record ProprietateView(
            @JsonProperty("id") Integer id,
            Integer proprietarId,
            Integer zonaId,
            TipProprietate tip,
            String adresa,
            BigDecimal suprafata,
            int numarCamere,
            int etaj,
            String facilitati,
            String descriere) {
        static ProprietateView from(Proprietate entity) {
            return new ProprietateView(
                    entity.getId(),
                    entity.getProprietar().getId(),
                    entity.getZona().getId(),
                    entity.getTipProprietate(),
                    entity.getAdresa(),
                    entity.getSuprafata(),
                    entity.getNumarCamere(),
                    entity.getEtaj(),
                    entity.getFacilitati(),
                    entity.getDescriere());
        }
    }

    public record ImgOfertaView(
            @JsonProperty("id") Integer id,
            String url,
            String descriere,
            int ordine,
            boolean principala,
            LocalDate dataIncarcare) {
        static ImgOfertaView from(ImgOferta entity) {
            return new ImgOfertaView(
                    entity.getId(),
                    entity.getUrl(),
                    entity.getDescriere(),
                    entity.getOrdineAfisare(),
                    entity.isEstePrincipala(),
                    entity.getDataIncarcare());
        }
    }

    public record OfertaView(
            @JsonProperty("id") Integer id,
            Integer proprietateId,
            Integer agentId,
            TipOferta tip,
            String descriere,
            BigDecimal pret,
            LocalDate dataCreare,
            StareOferta stare,
            List<ImgOfertaView> imagini) {
        static OfertaView from(Oferta entity) {
            return new OfertaView(
                    entity.getId(),
                    entity.getProprietate().getId(),
                    entity.getAgent() == null ? null : entity.getAgent().getId(),
                    entity.getTipOferta(),
                    entity.getDescriereScurta(),
                    entity.getPretListare(),
                    entity.getDataCreare(),
                    entity.getStare(),
                    entity.getImagini().stream().map(ImgOfertaView::from).toList());
        }
    }

    public record CerereZonaView(@JsonProperty("id") Integer id, Integer zonaId, int prioritate) {
        static CerereZonaView from(CerereZona entity) {
            return new CerereZonaView(
                    entity.getId(), entity.getZona().getId(), entity.getPrioritate());
        }
    }

    public record CerereView(
            @JsonProperty("id") Integer id,
            Integer clientId,
            TipCerere tip,
            TipProprietate tipProprietate,
            BigDecimal bugetMin,
            BigDecimal bugetMax,
            BigDecimal suprafataDorita,
            int nrCamereDorite,
            LocalDate dataCerere,
            StareCerere stare,
            List<CerereZonaView> zonePreferate) {
        static CerereView from(Cerere entity) {
            return new CerereView(
                    entity.getId(),
                    entity.getClient().getId(),
                    entity.getTipCerere(),
                    entity.getTipProprietate(),
                    entity.getBugetMin(),
                    entity.getBugetMax(),
                    entity.getSuprafataDorita(),
                    entity.getNrCamereDorite(),
                    entity.getDataCerere(),
                    entity.getStare(),
                    entity.getZonePreferate().stream().map(CerereZonaView::from).toList());
        }
    }

    public record VizionareView(
            @JsonProperty("id") Integer id,
            Integer agentId,
            LocalDateTime dataOra,
            String note,
            String feedback,
            Integer nivelInteres,
            DecizieClient decizie,
            StareVizionare stare) {
        static VizionareView from(Vizionare entity) {
            return new VizionareView(
                    entity.getId(),
                    entity.getAgent().getId(),
                    entity.getDataOra(),
                    entity.getNote(),
                    entity.getFeedback(),
                    entity.getNivelInteres(),
                    entity.getDecizie(),
                    entity.getStare());
        }
    }

    public record InteresView(
            @JsonProperty("id") Integer id,
            Integer clientId,
            Integer ofertaId,
            Integer cerereId,
            LocalDate dataInteres,
            String observatii,
            StareInteres stare,
            List<VizionareView> vizionari) {
        static InteresView from(Interes entity) {
            return new InteresView(
                    entity.getId(),
                    entity.getClient().getId(),
                    entity.getOferta().getId(),
                    entity.getCerere() == null ? null : entity.getCerere().getId(),
                    entity.getDataInteres(),
                    entity.getObservatii(),
                    entity.getStare(),
                    entity.getVizionari().stream().map(VizionareView::from).toList());
        }
    }

    public record PropunerePretView(
            @JsonProperty("id") Integer id,
            BigDecimal suma,
            ParteNegociere parte,
            LocalDate data,
            String observatii,
            StarePropunere stare) {
        static PropunerePretView from(PropunerePret entity) {
            return new PropunerePretView(
                    entity.getId(),
                    entity.getSuma(),
                    entity.getParte(),
                    entity.getDataPropunere(),
                    entity.getObservatii(),
                    entity.getStare());
        }
    }

    public record AgentRezultatView(
            @JsonProperty("id") Integer id, Integer agentId, BigDecimal pondere) {
        static AgentRezultatView from(AgentRezultat entity) {
            return new AgentRezultatView(
                    entity.getId(), entity.getAgent().getId(), entity.getPondereParticipare());
        }
    }

    public record ContractView(
            @JsonProperty("id") Integer id,
            TipRezultat tip,
            BigDecimal pretNegociat,
            BigDecimal avans,
            boolean avansPlatit,
            MetodaPlata metodaPlata,
            String graficPlati,
            String clauze,
            LocalDate dataInceput,
            LocalDate dataSfarsit,
            LocalDate dataSemnare,
            StareContract stare,
            String motivReziliere) {
        static ContractView from(Contract entity) {
            return new ContractView(
                    entity.getId(),
                    entity.getTipContract(),
                    entity.getPretNegociat(),
                    entity.getAvans(),
                    entity.isAvansPlatit(),
                    entity.getMetodaPlata(),
                    entity.getGraficPlati(),
                    entity.getClauze(),
                    entity.getDataInceput(),
                    entity.getDataSfarsit(),
                    entity.getDataSemnare(),
                    entity.getStare(),
                    entity.getMotivReziliere());
        }
    }

    public record RezultatView(
            @JsonProperty("id") Integer id,
            Integer interesId,
            Integer ofertaId,
            Integer agentId,
            TipRezultat tip,
            StareRezultat stare,
            BigDecimal pretConvenit,
            LocalDate dataRezultat,
            LocalDate dataFinalizare,
            String motivAnulare,
            BigDecimal comisionCumparator,
            BigDecimal comisionVanzator,
            boolean comisionCumparatorPlatit,
            boolean comisionVanzatorPlatit,
            ContractView contract,
            List<PropunerePretView> propuneri,
            List<AgentRezultatView> participanti) {
        static RezultatView from(Rezultat entity) {
            return new RezultatView(
                    entity.getId(),
                    entity.getInteres().getId(),
                    entity.getOferta().getId(),
                    entity.getAgentResponsabil().getId(),
                    entity.getTipRezultat(),
                    entity.getStare(),
                    entity.getPretConvenit(),
                    entity.getDataRezultat(),
                    entity.getDataFinalizare(),
                    entity.getMotivAnulare(),
                    entity.getComisionCumparator(),
                    entity.getComisionVanzator(),
                    entity.isComisionCumparatorPlatit(),
                    entity.isComisionVanzatorPlatit(),
                    entity.getContract() == null ? null : ContractView.from(entity.getContract()),
                    entity.getPropuneri().stream().map(PropunerePretView::from).toList(),
                    entity.getParticipanti().stream().map(AgentRezultatView::from).toList());
        }
    }
}