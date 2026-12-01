package com.coisee.covoiturage.config;

import com.coisee.covoiturage.dto.conducteur.ConducteurRequest;
import com.coisee.covoiturage.dto.passager.PassagerRequest;
import com.coisee.covoiturage.dto.pointarret.PointArretRequest;
import com.coisee.covoiturage.dto.reservation.ReservationRequest;
import com.coisee.covoiturage.dto.trajet.TrajetRequest;
import com.coisee.covoiturage.dto.vehicule.VehiculeRequest;
import com.coisee.covoiturage.repository.ConducteurRepository;
import com.coisee.covoiturage.repository.PassagerRepository;
import com.coisee.covoiturage.service.ConducteurService;
import com.coisee.covoiturage.service.PassagerService;
import com.coisee.covoiturage.service.ReservationService;
import com.coisee.covoiturage.service.TrajetService;
import com.coisee.covoiturage.service.VehiculeService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
@Profile("local")
public class DemoDataInitializer {

    @Bean
    CommandLineRunner seedDemoData(
            ConducteurRepository conducteurRepository,
            PassagerRepository passagerRepository,
            ConducteurService conducteurService,
            PassagerService passagerService,
            VehiculeService vehiculeService,
            TrajetService trajetService,
            ReservationService reservationService
    ) {
        return args -> {
            if (conducteurRepository.existsByEmailIgnoreCase("conducteur.demo01@covoiturage.local")) {
                System.out.println("Demo data already exists; skipping initialization.");
                return;
            }
            for (int index = 1; index <= 5; index++) {
                String suffix = "%02d".formatted(index);
                String driverEmail = "conducteur.demo" + suffix + "@covoiturage.local";
                String passengerEmail = "passager.demo" + suffix + "@covoiturage.local";

                var conducteur = conducteurRepository.findByEmailIgnoreCase(driverEmail)
                        .map(item -> conducteurService.findById(item.getId()))
                        .orElseGet(() -> conducteurService.create(new ConducteurRequest(
                                "Conducteur" + suffix, "Demo", driverEmail,
                                "06000000" + suffix, "PERMIS-DEMO-" + suffix
                        )));
                var passager = passagerRepository.findByEmailIgnoreCase(passengerEmail)
                        .map(item -> passagerService.findById(item.getId()))
                        .orElseGet(() -> passagerService.create(new PassagerRequest(
                                "Passager" + suffix, "Demo", passengerEmail, "07000000" + suffix
                        )));

                var vehicule = vehiculeService.create(new VehiculeRequest(
                        "Dacia", "Logan", "DEMO-" + suffix, "Blanc", 4, conducteur.id()
                ));

                LocalDateTime depart = LocalDateTime.now().plusDays(7 + index)
                        .withHour(9).withMinute(0).withSecond(0).withNano(0);
                var trajet = trajetService.publish(new TrajetRequest(
                        conducteur.id(), vehicule.id(), 3,
                        List.of(
                                new PointArretRequest("Rabat" + suffix, 0, depart, BigDecimal.ZERO),
                                new PointArretRequest("Casablanca" + suffix, 1, depart.plusHours(1), new BigDecimal("40.00")),
                                new PointArretRequest("Marrakech" + suffix, 2, depart.plusHours(4), new BigDecimal("120.00"))
                        )
                ));

                reservationService.reserve(new ReservationRequest(
                        passager.id(), trajet.id(), trajet.pointsArret().get(0).id(),
                        trajet.pointsArret().get(1).id(), 1
                ));
            }

            System.out.println("Demo data ready: 5 conducteurs, 5 passagers, 5 vehicules, 5 trajets, 15 points d'arret et 5 reservations.");
        };
    }
}
