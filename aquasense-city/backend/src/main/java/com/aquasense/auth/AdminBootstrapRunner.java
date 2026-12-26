package com.aquasense.auth;

import com.aquasense.common.ApiException;
import com.aquasense.config.SecurityProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** On startup, creates the administrator named in .env if it does not exist yet. Never logs the password. */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final SecurityProperties props;
    private final AdminProvisioningService provisioning;

    public AdminBootstrapRunner(SecurityProperties props, AdminProvisioningService provisioning) {
        this.props = props;
        this.provisioning = provisioning;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (props.adminEmail().isBlank()) {
            log.info("ADMIN_EMAIL is not set: no administrator is provisioned automatically.");
            return;
        }
        if (props.adminPassword().isBlank()) {
            log.warn("ADMIN_EMAIL is set but ADMIN_PASSWORD is empty: administrator not created.");
            return;
        }
        try {
            AdminProvisioningService.Outcome outcome =
                    provisioning.ensureAdmin(props.adminEmail(), props.adminPassword(), "Administrator");
            switch (outcome) {
                case CREATED -> log.info("Administrator account created for {}. Remove ADMIN_PASSWORD from .env now.",
                        props.adminEmail());
                case ALREADY_ADMIN -> log.info("Administrator {} already exists.", props.adminEmail());
                case EXISTS_NOT_ADMIN -> log.warn("{} already exists as a normal user and was NOT promoted. "
                        + "See the README for the manual SQL step.", props.adminEmail());
            }
        } catch (ApiException e) {
            log.error("Administrator could not be created: {}", e.getErrors().isEmpty() ? e.getMessage() : e.getErrors());
        } catch (RuntimeException e) {
            log.error("Administrator could not be created: {}", e.toString());
        }
    }
}
