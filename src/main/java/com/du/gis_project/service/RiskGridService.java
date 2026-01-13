package com.du.gis_project.service;

import com.du.gis_project.domain.entity.RiskGrid;
import com.du.gis_project.domain.entity.RiskPoint;
import com.du.gis_project.repository.RiskGridRepository;
import com.du.gis_project.repository.RiskPointRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RiskGridService {

    private final RiskPointRepository riskPointRepository;
    private final RiskGridRepository riskGridRepository;
    private final CsvImportService csvImportService;

    // 성남시 범위
    private static final double MIN_LAT = 37.35;
    private static final double MAX_LAT = 37.50;
    private static final double MIN_LNG = 127.05;
    private static final double MAX_LNG = 127.25;

    private static final double STEP = 0.002; // 약 200m

    @Transactional
    public void generateGridRisk() {
        System.out.println("generateGridRisk 실행됨");

        riskGridRepository.deleteAll();

        List<RiskPoint> points = riskPointRepository.findAll();
        List<RiskGrid> grids = new ArrayList<>();

        for (double lat = MIN_LAT; lat <= MAX_LAT; lat += STEP) {
            for (double lng = MIN_LNG; lng <= MAX_LNG; lng += STEP) {

                double score = calculateRisk(lat, lng, points);

                grids.add(RiskGrid.builder()
                        .centerLat(lat)
                        .centerLng(lng)
                        .riskScore(score)
                        .build());
            }
        }
        riskGridRepository.saveAll(grids);
        System.out.println("격자 위험도 생성 완료: " + grids.size());
    }

    private double calculateRisk(double lat, double lng, List<RiskPoint> points) {

        double safety = 0.0;
        double populationRisk = 0.0;

        for (RiskPoint p : points) {
            double dist = distance(lat, lng, p.getLatitude(), p.getLongitude());
            if (dist > 300) continue;

            switch (p.getType()) {
                case CCTV -> safety += 0.4;
                case STREET_LIGHT -> safety += 0.2;
                case POLICE -> safety += 0.5;
                case POPULATION -> populationRisk = Math.max(populationRisk, p.getWeight());
            }
        }

        safety = Math.min(safety, 1.0);

        double risk = (populationRisk * 0.6) + ((1 - safety) * 0.4);
        return Math.min(risk, 1.0);
    }

    private double distance(double lat1, double lon1, double lat2, double lon2) {
        return Math.sqrt(
                Math.pow(lat1 - lat2, 2) +
                        Math.pow(lon1 - lon2, 2)
        ) * 111000;
    }
}