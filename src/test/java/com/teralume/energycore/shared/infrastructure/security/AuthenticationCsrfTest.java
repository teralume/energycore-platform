package com.teralume.energycore.shared.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthenticationCsrfTest {
    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void cookieRequestsWithUnknownProvenanceRequireTheSpringToken() throws Exception {
        assertEquals(403, postSignOut("Cookie", "preference=test"));
        assertEquals(403, postSignOut("Sec-Fetch-Site", "same-site", "Cookie", "preference=test"));
        assertEquals(403, postSignOut("Referer", "https://example.org/"));
    }

    @Test
    void explicitlyAllowedFrontendAndSameOriginBrowserCanWrite() throws Exception {
        assertEquals(200, postSignOut("Origin", "http://localhost:4200", "Cookie", "preference=test"));
        assertEquals(200, postSignOut("Origin", "http://localhost:" + port, "Cookie", "preference=test"));
        assertEquals(200, postSignOut("Sec-Fetch-Site", "same-origin", "Cookie", "preference=test"));
    }

    @Test
    void untrustedOrOpaqueBrowserOriginsAreRejected() throws Exception {
        assertEquals(403, postSignOut("Origin", "https://example.org"));
        assertEquals(403, postSignOut("Origin", "null"));
        assertEquals(403, postSignOut("Sec-Fetch-Site", "cross-site"));
    }

    @Test
    void nativeClientsCanUseThePublicSignOutContract() throws Exception {
        assertEquals(200, postSignOut());
    }

    private int postSignOut(String... headers) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/auth/sign-out"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.noBody());
        if (headers.length > 0) {
            request.headers(headers);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
