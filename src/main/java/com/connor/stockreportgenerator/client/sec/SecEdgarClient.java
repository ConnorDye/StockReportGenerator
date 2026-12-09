package com.connor.stockreportgenerator.client.sec;

import com.connor.stockreportgenerator.client.sec.dto.CompanyConcept;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Component
public class SecEdgarClient {

    private final RestClient restClient;

    public SecEdgarClient(@Value("${app.sec.user-agent}") String userAgent) {
        this.restClient = RestClient.builder()
                .baseUrl("https://data.sec.gov")
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent) // e.g. "Your Name your@email.com"
                .build();
    }

    /** Empty if the company has never reported this tag (SEC returns 404). */
    public Optional<CompanyConcept> fetchConcept(String cik, String taxonomy, String tag) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/xbrl/companyconcept/CIK{cik}/{taxonomy}/{tag}.json", cik, taxonomy, tag)
                    .retrieve()
                    .body(CompanyConcept.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }
}
