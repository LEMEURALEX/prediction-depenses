package com.github.lemeuralex.prediction_depenses.mouvement.internal;

import java.net.URI;
import java.time.YearMonth;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.github.lemeuralex.prediction_depenses.commun.MoisValide;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementRequest;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/mouvements")
@RequiredArgsConstructor
class MouvementController {

    private final MouvementService mouvementService;

    @PostMapping
    public ResponseEntity<MouvementResponse> createMouvement(@Valid @RequestBody MouvementRequest request) {
        MouvementResponse response = mouvementService.createMouvement(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MouvementResponse> findMouvementById(@PathVariable Long id) {
        return ResponseEntity.ok(mouvementService.findMouvementById(id));
    }

    @GetMapping
    public ResponseEntity<List<MouvementResponse>> getMouvements(
            @RequestParam(required = false) @MoisValide YearMonth mois) {
        List<MouvementResponse> mouvements = mois == null
                ? mouvementService.getAllMouvements()
                : mouvementService.findMouvementsByMois(mois);
        return ResponseEntity.ok(mouvements);
    }

    @PutMapping("/{id}")
    public ResponseEntity<MouvementResponse> updateMouvement(@PathVariable Long id,
            @Valid @RequestBody MouvementRequest request) {
        return ResponseEntity.ok(mouvementService.updateMouvement(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMouvement(@PathVariable Long id) {
        mouvementService.deleteMouvement(id);
        return ResponseEntity.noContent().build();
    }

}
