package fr.factureia.factures;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/factures")
public class FactureController {

    private final FactureRepository repository;
    private final ControleFacture controle;

    public FactureController(FactureRepository repository, ControleFacture controle) {
        this.repository = repository;
        this.controle = controle;
    }

    @GetMapping
    public List<Facture> lister() {
        return repository.lister();
    }

    @GetMapping("/{numero}")
    public Facture lire(@PathVariable("numero") String numero) {
        return repository.trouver(numero).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Facture introuvable : " + numero));
    }

    @GetMapping("/{numero}/controle")
    public ResultatControle controler(@PathVariable("numero") String numero) {
        return controle.controler(lire(numero));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Facture ajouter(@RequestBody Facture facture) {
        if (facture.numero() == null || facture.numero().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le numéro de facture est obligatoire");
        }
        if (!repository.ajouter(facture)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce numéro de facture existe déjà");
        }
        return facture;
    }
}
