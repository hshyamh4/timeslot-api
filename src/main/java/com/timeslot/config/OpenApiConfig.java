package com.timeslot.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Timeslot API")
                .description("""
                    High-performance meeting scheduling platform.
                    
                    ## Core Concepts
                    - **User**: registers and gets a personal Calendar automatically.
                    - **Calendar**: belongs to one user; contains TimeSlots.
                    - **TimeSlot**: a time window with status FREE | BUSY | BOOKED.
                    - **Meeting**: a BOOKED slot enriched with title, description, and participants.
                    
                    ## Flow
                    1. Create a user → calendar created automatically.
                    2. Add FREE slots to the calendar.
                    3. Mark slots BUSY to block time without a meeting.
                    4. Book a meeting on a FREE slot → status becomes BOOKED.
                    5. Query availability to see free/busy/booked breakdown.
                    """)
                .version("1.0.0")
                .contact(new Contact().name("Doodle Backend Challenge")));
    }
}
