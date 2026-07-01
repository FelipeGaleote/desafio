package com.graintransport.scaleweighing.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.graintransport.scaleweighing.scale.Scale;
import com.graintransport.scaleweighing.scale.ScaleRepository;
import com.graintransport.scaleweighing.branch.Branch;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScaleApiKeyFilterTest {

    @Mock
    private ScaleRepository scaleRepository;

    @Mock
    private FilterChain filterChain;

    private ApiKeyHasher apiKeyHasher;
    private ScaleApiKeyFilter filter;

    private static final String BODY = "{\"id\":\"BAL-001\",\"plate\":\"ABC1D23\",\"weight\":1000}";

    @BeforeEach
    void setUp() {
        apiKeyHasher = new ApiKeyHasher();
        filter = new ScaleApiKeyFilter(scaleRepository, apiKeyHasher, new ObjectMapper());
    }

    private Scale scaleWithKey(String plainTextKey) {
        Branch branch = new Branch("Test Branch", "F1", "City", "SP");
        return new Scale("BAL-001", branch, "Scale 1", BigDecimal.ZERO, apiKeyHasher.hash(plainTextKey));
    }

    @Test
    void allowsRequestWithCorrectKey() throws Exception {
        when(scaleRepository.findById("BAL-001")).thenReturn(Optional.of(scaleWithKey("correct-key")));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/ingest/weighings");
        request.addHeader("X-Scale-Api-Key", "correct-key");
        request.setContent(BODY.getBytes());
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(any(), eq(response));
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void rejectsRequestWithoutHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/ingest/weighings");
        request.setContent(BODY.getBytes());
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verifyNoInteractions(filterChain);
        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void rejectsIncorrectKey() throws Exception {
        when(scaleRepository.findById("BAL-001")).thenReturn(Optional.of(scaleWithKey("correct-key")));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/ingest/weighings");
        request.addHeader("X-Scale-Api-Key", "wrong-key");
        request.setContent(BODY.getBytes());
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verifyNoInteractions(filterChain);
        assertThat(response.getStatus()).isEqualTo(403);
    }

    @Test
    void doesNotApplyFilterOutsideIngestPrefix() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/branches");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(scaleRepository);
    }
}
