package org.pario.npv.runner;

import lombok.extern.slf4j.Slf4j;
import org.pario.npv.model.Coordinates;
import org.pario.npv.model.GeomDatum;
import org.pario.npv.repo.CoordinatesRepo;
import org.pario.npv.repo.GeomData;
import org.pario.npv.service.CoordinatesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class DatabaseSeeder implements CommandLineRunner {

    @Autowired
    private GeomData geomData;
    @Autowired
    private CoordinatesRepo coordinatesRepo;
    @Autowired
    CoordinatesService coordinatesService;

    @Override
    public void run(String... args) throws Exception {
        List<Long> documentIds = coordinatesRepo.findDistinctDocumentIds();

        for (Long documentId : documentIds) {
            if (geomData.existsByDocumentId(documentId)) {
                continue; // already seeded
            }
            List<Coordinates> coords = coordinatesRepo.findByDocumentId(documentId);

            if (coords.size() < 3) {
                continue; // invalid polygon
            }
            String wkt = coordinatesService.toPolygonWkt(coords);
            GeomDatum geomDatum = new GeomDatum();
            geomDatum.setDocumentId(documentId);
            geomData.save(geomDatum);
            geomData.insertGeom(documentId, wkt);;
        }
    }

}