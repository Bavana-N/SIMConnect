package com.sim.portal.controller;

import com.sim.portal.entity.SimOffers;
import com.sim.portal.repository.SimOffersRepository;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/offers")
public class OfferController {
    private final SimOffersRepository offersRepository;
    public OfferController(SimOffersRepository offersRepository) { this.offersRepository = offersRepository; }
    @GetMapping
    public ResponseEntity<List<SimOffers>> getOffers() { return ResponseEntity.ok(offersRepository.findAll()); }
}
