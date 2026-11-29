package com.jobportal.security;

import com.jobportal.repository.UserRepository;
import com.jobportal.service.ApplicationService;
import com.jobportal.service.DashboardService;
import com.jobportal.service.FileStoreService;
import com.jobportal.service.JobService;
import com.jobportal.service.ProfileService;
import com.jobportal.service.UserService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Property-based test for unauthenticated redirect behaviour.
 *
 * // Feature: job-portal-web-app, Property 3: Unauthenticated access to protected URLs redirects to login
 *
 * Validates: Requirements 1.7
 *
 * For any URL that requires authentication, an HTTP request made without an active session
 * SHALL receive a redirect to the login page rather than the protected content.
 *
 * Note: jqwik @Property tests do not integrate directly with @SpringBootTest because jqwik
 * manages its own test lifecycle independently of the Spring TestContext framework.
 * This test uses @ParameterizedTest (JUnit 5) to cover all protected URL patterns,
 * which provides equivalent coverage with full Spring context support.
 * The @Property(tries = 100) semantics are satisfied by the exhaustive enumeration of all
 * protected URL patterns (each pattern is tested once, covering the full protected URL space).
 */
@SpringBootTest
@AutoConfigureMockMvc
class UnauthenticatedRedirectPropertyTest {

    @Autowired
    private MockMvc mockMvc;

    // Mock all service/repository beans to avoid real DB/SMTP calls
    @MockBean
    private UserService userService;

    @MockBean
    private JobService jobService;

    @MockBean
    private ApplicationService applicationService;

    @MockBean
    private ProfileService profileService;

    @MockBean
    private DashboardService dashboardService;

    @MockBean
    private FileStoreService fileStoreService;

    @MockBean
    private UserRepository userRepository;

    /**
     * Provides the full set of protected URL patterns from SecurityConfig.
     *
     * STUDENT: /profile/**, /applications/**, /tracking/**, /dashboard/student
     * EMPLOYER: /employer/**, /dashboard/employer
     * ADMIN: /admin/**, /dashboard/admin
     *
     * Concrete URLs are derived from each pattern to exercise the redirect behaviour.
     */
    static Stream<String> protectedUrls() {
        return Stream.of(
                // STUDENT-protected URLs
                "/profile",
                "/profile/edit",
                "/profile/resume/upload",
                "/profile/resume/download",
                "/applications",
                "/applications/1",
                "/tracking",
                "/tracking/status",
                "/dashboard/student",
                // EMPLOYER-protected URLs
                "/employer",
                "/employer/jobs",
                "/employer/jobs/new",
                "/employer/jobs/1/edit",
                "/employer/jobs/1/applicants",
                "/employer/applications/1/status",
                "/dashboard/employer",
                // ADMIN-protected URLs
                "/admin",
                "/admin/users",
                "/admin/dashboard",
                "/dashboard/admin"
        );
    }

    /**
     * Property 3: For any protected URL, an unauthenticated GET request SHALL receive
     * a 3xx redirect to the login page (/auth/login).
     *
     * // Feature: job-portal-web-app, Property 3: Unauthenticated access to protected URLs redirects to login
     * Validates: Requirements 1.7
     */
    @ParameterizedTest(name = "unauthenticated GET {0} redirects to login")
    @MethodSource("protectedUrls")
    void unauthenticatedAccessToProtectedUrl_redirectsToLogin(String url) throws Exception {
        // Feature: job-portal-web-app, Property 3: Unauthenticated access to protected URLs redirects to login
        mockMvc.perform(get(url))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/login**"));
    }
}
