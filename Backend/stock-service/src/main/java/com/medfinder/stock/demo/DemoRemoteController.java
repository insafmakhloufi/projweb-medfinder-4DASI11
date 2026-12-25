package com.medfinder.stock.demo;

import com.medfinder.stock.client.MedicineDto;
import com.medfinder.stock.client.PharmacyDto;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Simule MS1 et MS2 tant que leurs API ne sont pas prêtes. Actif seulement avec le profil demo :
 * les clients Feign appellent alors ces adresses au lieu de passer par Eureka.
 */
@Profile("demo")
@RestController
@RequestMapping("/demo/api/v1")
public class DemoRemoteController {

    private static final List<MedicineDto> MEDICINES = List.of(
            new MedicineDto(1L, "Doliprane 1000 mg"),
            new MedicineDto(2L, "Augmentin 1 g"),
            new MedicineDto(3L, "Ventoline 100 µg"),
            new MedicineDto(4L, "Gaviscon"));

    private static final List<PharmacyDto> PHARMACIES = List.of(
            new PharmacyDto(1L, "Pharmacie Centrale", "Avenue Habib Bourguiba", "Tunis", "71000001", "pharmacien1"),
            new PharmacyDto(2L, "Pharmacie du Lac", "Rue du Lac", "Tunis", "71000002", "pharmacien2"),
            new PharmacyDto(3L, "Pharmacie Ennasr", "Avenue Hédi Nouira", "Ariana", "71000003", "pharmacien2"));

    @GetMapping("/medicines/{id}")
    public ResponseEntity<MedicineDto> medicine(@PathVariable Long id) {
        return ResponseEntity.of(MEDICINES.stream().filter(m -> m.id().equals(id)).findFirst());
    }

    @GetMapping("/pharmacies/{id}")
    public ResponseEntity<PharmacyDto> pharmacy(@PathVariable Long id) {
        return ResponseEntity.of(PHARMACIES.stream().filter(p -> p.id().equals(id)).findFirst());
    }
}
