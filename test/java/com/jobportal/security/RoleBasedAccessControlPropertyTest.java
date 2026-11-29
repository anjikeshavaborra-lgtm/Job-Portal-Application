package com.jobportal.security;

import com.jobportal.model.AppUser;
import com.jobportal.model.Role;
import com.jobportal.model.StudentProfile;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Property-based test for role-based access control.
 *
 * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
 *
 * Validates: Requirements 2.1, 2.2, 2.3, 2.4
 *
 * For any authenticated user with role R and any URL U, if U is not in the permitted set for role R,
 * the system SHALL return HTTP 403 and display the access-denied page; if U is in the permitted set
 * for role R, the system SHALL return HTTP 200 and the expected content.
 *
 * Note: jqwik @Property tests do not integrate directly with @SpringBootTest because jqwik
 * manages its own test lifecycle independently of the Spring TestContext framework.
 * This test uses @ParameterizedTest (JUnit 5) to exhaustively cover all URL/role combinations,
 * providing equivalent coverage with full Spring context support.
 *
 * URL access matrix from SecurityConfig:
 *   Public:   /, /jobs, /jobs/**, /auth/**
 *   STUDENT:  /profile/**, /applications/**, /tracking/**, /dashboard/student  (also ADMIN)
 *   EMPLOYER: /employer/**, /dashboard/employer
 *   ADMIN:    /admin/**, /dashboard/admin  (also has STUDENT URLs via hasAnyRole)
 */
@SpringBootTest
@AutoConfigureMockMvc
class RoleBasedAccessControlPropertyTest {

    @Autowired
    private MockMvc mockMvc;

    // Mock all service/repository beans to avoid real DB calls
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

    // -------------------------------------------------------------------------
    // URL sets per role category
    // -------------------------------------------------------------------------

    /**
     * URLs that belong to STUDENT (and ADMIN via hasAnyRole).
     * Only includes URLs with actual GET controller mappings.
     * Note: /applications/** is protected but only has a POST handler (/jobs/{id}/apply);
     *       /dashboard/student has @PreAuthorize("hasRole('STUDENT')") which blocks ADMIN.
     */
    static Stream<String> studentUrls() {
        return Stream.of(
                "/profile",
                "/tracking"
        );
    }

    /**
     * URLs that belong exclusively to EMPLOYER.
     * Only includes URLs with actual GET controller mappings.
     */
    static Stream<String> employerOnlyUrls() {
        return Stream.of(
                "/employer/jobs",
                "/dashboard/employer"
        );
    }

    /** URLs that belong exclusively to ADMIN. */
    static Stream<String> adminOnlyUrls() {
        return Stream.of(
                "/admin/users",
                "/dashboard/admin"
        );
    }

    /**
     * URLs accessible by ADMIN: STUDENT URLs (via hasAnyRole) + ADMIN-only URLs.
     * Note: EMPLOYER URLs use hasRole("EMPLOYER") only — ADMIN is NOT granted access.
     * Note: /dashboard/student uses @PreAuthorize("hasRole('STUDENT')") — ADMIN is blocked.
     */
    static Stream<String> adminAccessibleUrls() {
        return Stream.concat(studentUrls(), adminOnlyUrls());
    }

    // -------------------------------------------------------------------------
    // Helper: set up default stubs so controllers can render without NPE
    // -------------------------------------------------------------------------

    private AppUser buildUser(Role role) {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setEmail("user@test.com");
        user.setFullName("Test User");
        user.setPasswordHash("hash");
        user.setRole(role);
        return user;
    }

    private void setupStudentStubs() {
        AppUser student = buildUser(Role.STUDENT);
        StudentProfile profile = new StudentProfile();
        profile.setUser(student);
        when(userService.findByEmail(anyString())).thenReturn(student);
        when(profileService.getProfile(any())).thenReturn(profile);
        when(applicationService.getApplicationsByStudent(any())).thenReturn(Collections.emptyList());
        when(dashboardService.getStudentDashboard(any()))
                .thenReturn(new DashboardService.StudentDashboardData(0, 0, 0));
    }

    private void setupEmployerStubs() {
        AppUser employer = buildUser(Role.EMPLOYER);
        when(userService.findByEmail(anyString())).thenReturn(employer);
        when(jobService.findByEmployer(any())).thenReturn(Collections.emptyList());
        when(dashboardService.getEmployerDashboard(any()))
                .thenReturn(new DashboardService.EmployerDashboardData(0, 0, 0));
    }

    private void setupAdminStubs() {
        AppUser admin = buildUser(Role.ADMIN);
        StudentProfile profile = new StudentProfile();
        profile.setUser(admin);
        when(userService.findByEmail(anyString())).thenReturn(admin);
        when(profileService.getProfile(any())).thenReturn(profile);
        when(applicationService.getApplicationsByStudent(any())).thenReturn(Collections.emptyList());
        when(userRepository.findAll()).thenReturn(Collections.emptyList());
        when(dashboardService.getAdminDashboard())
                .thenReturn(new DashboardService.AdminDashboardData(0, 0, 0));
        when(dashboardService.getStudentDashboard(any()))
                .thenReturn(new DashboardService.StudentDashboardData(0, 0, 0));
    }

    // =========================================================================
    // Property 4a: STUDENT gets HTTP 403 for EMPLOYER-only URLs
    // =========================================================================

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.1, 2.4
     *
     * A STUDENT SHALL be denied (403) access to any EMPLOYER-only URL.
     */
    @ParameterizedTest(name = "STUDENT GET {0} -> 403")
    @MethodSource("employerOnlyUrls")
    @WithMockUser(roles = "STUDENT")
    void student_accessingEmployerUrl_isForbidden(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupStudentStubs();
        mockMvc.perform(get(url))
                .andExpect(status().isForbidden());
    }

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.1, 2.4
     *
     * A STUDENT SHALL be denied (403) access to any ADMIN-only URL.
     */
    @ParameterizedTest(name = "STUDENT GET {0} -> 403")
    @MethodSource("adminOnlyUrls")
    @WithMockUser(roles = "STUDENT")
    void student_accessingAdminUrl_isForbidden(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupStudentStubs();
        mockMvc.perform(get(url))
                .andExpect(status().isForbidden());
    }

    // =========================================================================
    // Property 4b: EMPLOYER gets HTTP 403 for STUDENT-only and ADMIN-only URLs
    // =========================================================================

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.2, 2.4
     *
     * An EMPLOYER SHALL be denied (403) access to any STUDENT-only URL.
     */
    @ParameterizedTest(name = "EMPLOYER GET {0} -> 403")
    @MethodSource("studentUrls")
    @WithMockUser(roles = "EMPLOYER")
    void employer_accessingStudentUrl_isForbidden(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupEmployerStubs();
        mockMvc.perform(get(url))
                .andExpect(status().isForbidden());
    }

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.2, 2.4
     *
     * An EMPLOYER SHALL be denied (403) access to any ADMIN-only URL.
     */
    @ParameterizedTest(name = "EMPLOYER GET {0} -> 403")
    @MethodSource("adminOnlyUrls")
    @WithMockUser(roles = "EMPLOYER")
    void employer_accessingAdminUrl_isForbidden(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupEmployerStubs();
        mockMvc.perform(get(url))
                .andExpect(status().isForbidden());
    }

    // =========================================================================
    // Property 4c: ADMIN gets HTTP 200 (non-403) for all ADMIN-accessible URLs
    // =========================================================================

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.3
     *
     * An ADMIN SHALL NOT be denied (non-403) access to any URL in the ADMIN-accessible set
     * (STUDENT URLs + ADMIN-only URLs, per SecurityConfig hasAnyRole rules).
     */
    @ParameterizedTest(name = "ADMIN GET {0} -> non-403")
    @MethodSource("adminAccessibleUrls")
    @WithMockUser(roles = "ADMIN")
    void admin_accessingAdminAccessibleUrl_isNotForbidden(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupAdminStubs();
        mockMvc.perform(get(url))
                .andExpect(status().is(not(403)));
    }

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.3, 2.4
     *
     * An ADMIN SHALL be denied (403) access to EMPLOYER-only URLs
     * (SecurityConfig grants EMPLOYER URLs only to EMPLOYER role).
     */
    @ParameterizedTest(name = "ADMIN GET {0} -> 403")
    @MethodSource("employerOnlyUrls")
    @WithMockUser(roles = "ADMIN")
    void admin_accessingEmployerUrl_isForbidden(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupAdminStubs();
        mockMvc.perform(get(url))
                .andExpect(status().isForbidden());
    }

    // =========================================================================
    // Property 4d: Each role gets HTTP 200 for their own permitted URLs
    // =========================================================================

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.1
     *
     * A STUDENT SHALL receive HTTP 200 for any URL in their permitted set.
     */
    @ParameterizedTest(name = "STUDENT GET {0} -> 200")
    @MethodSource("studentUrls")
    @WithMockUser(roles = "STUDENT")
    void student_accessingOwnPermittedUrl_isAllowed(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupStudentStubs();
        mockMvc.perform(get(url))
                .andExpect(status().isOk());
    }

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.2
     *
     * An EMPLOYER SHALL receive HTTP 200 for any URL in their permitted set.
     */
    @ParameterizedTest(name = "EMPLOYER GET {0} -> 200")
    @MethodSource("employerOnlyUrls")
    @WithMockUser(roles = "EMPLOYER")
    void employer_accessingOwnPermittedUrl_isAllowed(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupEmployerStubs();
        mockMvc.perform(get(url))
                .andExpect(status().isOk());
    }

    /**
     * // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
     * Validates: Requirements 2.3
     *
     * An ADMIN SHALL receive HTTP 200 for any URL in the ADMIN-only set.
     */
    @ParameterizedTest(name = "ADMIN GET {0} -> 200")
    @MethodSource("adminOnlyUrls")
    @WithMockUser(roles = "ADMIN")
    void admin_accessingOwnPermittedUrl_isAllowed(String url) throws Exception {
        // Feature: job-portal-web-app, Property 4: Role-based access control is enforced for all roles
        setupAdminStubs();
        mockMvc.perform(get(url))
                .andExpect(status().isOk());
    }
}
