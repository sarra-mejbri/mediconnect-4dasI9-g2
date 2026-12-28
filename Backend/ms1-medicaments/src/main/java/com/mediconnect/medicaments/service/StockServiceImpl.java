package com.mediconnect.medicaments.service;

import com.mediconnect.medicaments.entity.Medicament;
import com.mediconnect.medicaments.entity.Pharmacie;
import com.mediconnect.medicaments.entity.Stock;
import com.mediconnect.medicaments.producer.MedicamentProducer;
import com.mediconnect.medicaments.repository.MedicamentRepository;
import com.mediconnect.medicaments.repository.PharmacieRepository;
import com.mediconnect.medicaments.repository.StockRepository;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@AllArgsConstructor
public class StockServiceImpl implements IStockService {

    StockRepository stockRepository;
    PharmacieRepository pharmacieRepository;
    MedicamentRepository medicamentRepository;
    MedicamentProducer medicamentProducer;

    @Override
    public Stock addStock(Stock stock) {
        return enregistrer(stock);
    }

    @Override
    public Stock updateStock(Stock stock) {
        return enregistrer(stock);
    }

    @Override
    public Stock retrieveStock(Long id) {
        return stockRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock introuvable"));
    }

    @Override
    public List<Stock> retrieveAllStocks() {
        return stockRepository.findAll();
    }

    @Override
    public void deleteStock(Long id) {
        stockRepository.deleteById(id);
    }

    @Override
    public Stock affecterStockAPharmacieEtMedicament(Stock stock, Long idPharmacie, Long idMedicament) {
        Pharmacie pharmacie = pharmacieRepository.findById(idPharmacie)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacie introuvable"));
        Medicament medicament = medicamentRepository.findById(idMedicament)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Médicament introuvable"));

        stock.setPharmacie(pharmacie);
        stock.setMedicament(medicament);

        return enregistrer(stock);
    }

    /** Enregistre le stock et publie StockFaible s'il vient de passer sous son seuil */
    private Stock enregistrer(Stock stock) {
        boolean etaitFaible = stock.getId() != null
                && stockRepository.findById(stock.getId()).map(Stock::estFaible).orElse(false);
        Stock enregistre = stockRepository.save(stock);
        if (!etaitFaible && enregistre.estFaible()) {
            medicamentProducer.envoyerStockFaible(enregistre);
        }
        return enregistre;
    }

    @Override
    public List<Stock> retrieveStocksFaibles(int seuil) {
        return stockRepository.findByQuantiteLessThanEqual(seuil);
    }

    @Override
    public List<Stock> retrieveStocksByPharmacie(Long idPharmacie) {
        return stockRepository.findByPharmacieId(idPharmacie);
    }
}
