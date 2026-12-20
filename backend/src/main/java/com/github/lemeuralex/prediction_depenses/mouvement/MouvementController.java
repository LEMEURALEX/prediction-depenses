package com.github.lemeuralex.prediction_depenses.mouvement;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@RequestMapping("/api/mouvements")
public class MouvementController {

    MouvementService mouvementService;

    @Transactional
    public MouvementResponse createMouvement(MouvementRequest request) {
        return mouvementService.createMouvement(request);
    }

    @Transactional(readOnly = true)
    @RequestMapping("/{id}")
    public MouvementResponse findMouvementById(Long id) {
        return mouvementService.findMouvementById(id);
    }

    @Transactional(readOnly = true)
    @RequestMapping("/all")
    public List<MouvementResponse> getAllMouvements() {
        return mouvementService.getAllMouvements();
    }

    @Transactional
    @RequestMapping(value = "/{id}", method = RequestMethod.DELETE)
    public void deleteMouvement(Long id) {
        mouvementService.deleteMouvement(id);
    }

}
