package com.warriors.sponsors.config;

import com.warriors.sponsors.entity.ConventionPartenariat;
import com.warriors.sponsors.entity.PackSponsoring;
import com.warriors.sponsors.entity.Sponsor;
import com.warriors.sponsors.enums.StatutPaiement;
import com.warriors.sponsors.repository.ConventionRepository;
import com.warriors.sponsors.repository.PackSponsoringRepository;
import com.warriors.sponsors.repository.SponsorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final PackSponsoringRepository packRepository;
    private final SponsorRepository sponsorRepository;
    private final ConventionRepository conventionRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (packRepository.count() > 0 || sponsorRepository.count() > 0) {
            return;
        }

        PackSponsoring bronze = new PackSponsoring();
        bronze.setNomPack("Pack Bronze");
        bronze.setTarif(2500.0);
        bronze.setStandInclus(false);

        PackSponsoring silver = new PackSponsoring();
        silver.setNomPack("Pack Silver");
        silver.setTarif(5000.0);
        silver.setStandInclus(true);

        PackSponsoring gold = new PackSponsoring();
        gold.setNomPack("Pack Gold");
        gold.setTarif(10000.0);
        gold.setStandInclus(true);

        List<PackSponsoring> packs = packRepository.saveAll(List.of(bronze, silver, gold));
        PackSponsoring savedSilver = packs.get(1);
        PackSponsoring savedGold = packs.get(2);

        Sponsor sofrecom = new Sponsor();
        sofrecom.setNomEntreprise("Sofrecom Tunisie");
        sofrecom.setContactEmail("campus@sofrecom.com");
        sofrecom.setLogoUrl("https://logo.clearbit.com/sofrecom.com");

        Sponsor vermeg = new Sponsor();
        vermeg.setNomEntreprise("Vermeg Innovation");
        vermeg.setContactEmail("events@vermeg.com");
        vermeg.setLogoUrl("https://logo.clearbit.com/vermeg.com");

        Sponsor tt = new Sponsor();
        tt.setNomEntreprise("Tunisie Telecom");
        tt.setContactEmail("partenariats@tunisietelecom.tn");
        tt.setLogoUrl("https://logo.clearbit.com/tunisietelecom.tn");

        List<Sponsor> sponsors = sponsorRepository.saveAll(List.of(sofrecom, vermeg, tt));

        if (conventionRepository.count() == 0) {
            ConventionPartenariat conv1 = new ConventionPartenariat();
            conv1.setSponsor(sponsors.get(0));
            conv1.setPack(savedGold);
            conv1.setEvenementId(1L);
            conv1.setBudgetAlloue(10000.0);
            conv1.setStatutPaiement(StatutPaiement.ACCEPTEE);

            ConventionPartenariat conv2 = new ConventionPartenariat();
            conv2.setSponsor(sponsors.get(1));
            conv2.setPack(savedSilver);
            conv2.setEvenementId(2L);
            conv2.setBudgetAlloue(5000.0);
            conv2.setStatutPaiement(StatutPaiement.EN_ATTENTE);

            conventionRepository.saveAll(List.of(conv1, conv2));
        }

        log.info("Données initiales de démonstration créées pour sponsors (3 packs, 3 partenaires, 2 conventions).");
    }
}
