package com.agentgate.gateway.identity;

import com.agentgate.gateway.TestcontainersConfiguration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * server.forward-headers-strategy: the OAuth metadata "issuer" is built from the request URL,
 * so it shows whether X-Forwarded-* headers are trusted.
 */
class ForwardedHeadersIntegrationTest {

    static final String METADATA = "/.well-known/oauth-authorization-server";

    static MvcTestResult metadataViaTunnel(MockMvcTester mvc) {
        return mvc.get().uri(METADATA)
                .header("X-Forwarded-Proto", "https")
                .header("X-Forwarded-Host", "demo.trycloudflare.com")
                .exchange();
    }

    /** Default (none): a client talking to port 8080 directly cannot fake the public URL. */
    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    @Import(TestcontainersConfiguration.class)
    class ByDefault {

        @Autowired
        MockMvcTester mvc;

        @Test
        void forwardedHeadersAreIgnored() {
            assertThat(metadataViaTunnel(mvc)).hasStatusOk().bodyJson()
                    .hasPathSatisfying("$.issuer", v -> v.assertThat().isEqualTo("http://localhost"));
        }
    }

    /** Behind cloudflared (FORWARD_HEADERS_STRATEGY=framework): the public https URL is used. */
    @Nested
    @SpringBootTest(properties = "server.forward-headers-strategy=framework")
    @AutoConfigureMockMvc
    @Import(TestcontainersConfiguration.class)
    class BehindATunnel {

        @Autowired
        MockMvcTester mvc;

        @Test
        void issuerUsesThePublicHttpsUrl() {
            assertThat(metadataViaTunnel(mvc)).hasStatusOk().bodyJson()
                    .hasPathSatisfying("$.issuer", v -> v.assertThat().isEqualTo("https://demo.trycloudflare.com"));
        }
    }
}
