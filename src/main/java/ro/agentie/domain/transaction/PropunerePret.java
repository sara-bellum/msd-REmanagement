package ro.agentie.domain.transaction;

import com.fasterxml.jackson.annotation.JsonBackReference;

import jakarta.persistence.*;


import ro.agentie.domain.shared.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** A proposal is an owned child of Rezultat, including its negotiation history. */
@Entity
@Table(
        name = "propuneri_pret",
        uniqueConstraints = @UniqueConstraint(columnNames = {"rezultat_id", "domain_id"}))
public class PropunerePret extends Entitate {
    protected PropunerePret() {}

    // domainId is local to this result; persistenceId remains the unique database key.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rezultat_id", nullable = false)
    private Rezultat rezultat;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal suma;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ParteNegociere parte;

    @Column(nullable = false)
    private LocalDate dataPropunere;

    @Column(length = 2000)
    private String observatii;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StarePropunere stare = StarePropunere.IN_ASTEPTARE;

    PropunerePret(
            Integer id,
            Rezultat rezultat,
            BigDecimal suma,
            ParteNegociere parte,
            LocalDate data,
            String observatii) {
        super(id);
        this.rezultat = Objects.requireNonNull(rezultat);
        this.suma = Reguli.pozitiv(suma, "Suma");
        Reguli.cere(suma.stripTrailingZeros().scale() <= 2, "Suma are maximum doua zecimale!");
        this.parte = Objects.requireNonNull(parte);
        dataPropunere = Objects.requireNonNull(data);
        this.observatii = observatii;
    }

    void accepta() {
        verifica();
        stare = StarePropunere.ACCEPTATA;
    }

    void respinge() {
        verifica();
        stare = StarePropunere.RESPINSA;
    }

    void marcheazaContrapropusa() {
        verifica();
        stare = StarePropunere.CONTRAPROPUSA;
    }

    private void verifica() {
        Reguli.cere(stare == StarePropunere.IN_ASTEPTARE, "Propunerea nu este in asteptare!");
    }

    @JsonBackReference("propuneri")
    public Rezultat getRezultat() {
        return rezultat;
    }

    public Integer getIdPropunere() {
        return getId();
    }

    public BigDecimal getSuma() {
        return suma;
    }

    public ParteNegociere getParte() {
        return parte;
    }

    public LocalDate getDataPropunere() {
        return dataPropunere;
    }

    public String getObservatii() {
        return observatii;
    }

    public StarePropunere getStare() {
        return stare;
    }
}
