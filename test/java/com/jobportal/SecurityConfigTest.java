package com.jobportal;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Security access matrix tests verifying URL-level authorization rules.
 *
 * Validates: Requirements 2.1, 2.2, 2.3, 2.4
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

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

    private AppUser studentUser;
    private AppUser employerUser;
    private AppUser adminUser;

    @BeforeEach
    void setUp() {
        studentUser = new AppUser();
        studentUser.setId(1L);
        studentUser.setEmail("student@test.com");
        studentUser.setFullName("Test Student");
        studentUser.setPasswordHash("hash");
        studentUser.setRole(Role.STUDENT);

        employerUser = new AppUser();
        employerUser.setId(2L);
        employerUser.setEmail("employer@test.com");
        employerUser.setFullName("Test Employer");
        employerUser.setPasswordHash("hash");
        employerUser.setRole(Role.EMPLOYER);

        adminUser = new AppUser();
        adminUser.setId(3L);
        adminUser.setEmail("admin@test.com");
        adminUser.setFullName("Test Admin");
        adminUser.setPasswordHash("hash");
        adminUser.setRole(Role.ADMIN);

        StudentProfile profile = new StudentProfile();
        profile.setUser(studentUser);

        // Default stubs — controllers call these after security passes
        when(userService.findByEmail(anyString())).thenReturn(studentUser);
        when(profileService.getProfile(any())).thenReturn(profile);
        when(applicationService.getApplicationsByStudent(any())).thenReturn(Collections.emptyList());
        when(jobService.findByEmployer(any())).thenReturn(Collections.emptyList());
        when(jobService.findAllActive()).thenReturn(Collections.emptyList());
        when(userRepository.findAll()).thenReturn(Collections.emptyList());
        when(dashboardService.getAdminDashboard())
                .thenReturn(new DashboardService.AdminDashboardData(0, 0, 0));
        when(dashboardService.getStudentDashboard(any()))
                .thenReturn(new DashboardService.StudentDashboardData(0, 0, 0));
        when(dashboardService.getEmployerDashboard(any()))
                .thenReturn(new DashboardService.EmployerDashboardData(0, 0, 0));
    }

    // -------------------------------------------------------------------------
    // Public URLs — accessible without authentication (not 401/403)
    // -------------------------------------------------------------------------

    @Test
    @WithAnonymousUser
    void publicHome_anonymousUser_isAccessible() throws Exception {
        // / is public — must not return 401 or 403
        mockMvc.perform(get("/"))
                .andExpect(status().is(not(401)))
                .andExpect(status().is(not(403)));
    }

    @Test
    @WithAnonymousUser
    void publicJobs_anonymousUser_isAccessible() throws Exception {
        mockMvc.perform(get("/jobs"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    @WithAnonymousUser
    void publicLoginPage_anonymousUser_isAccessible() throws Exception {
        mockMvc.perform(get("/auth/login"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    @WithAnonymousUser
    void publicRegisterPage_anonymousUser_isAccessible() throws Exception {
        mockMvc.perform(get("/auth/register"))
                .andExpect(status().is2xxSuccessful());
    }

    // -------------------------------------------------------------------------
    // STUDENT-only URLs
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(roles = "STUDENT")
    void profilePage_studentRole_isAllowed() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYER")
    void profilePage_employerRole_isForbidden() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void profilePage_adminRole_isAllowed() throws Exception {
        // ADMIN has all access — security config grants ADMIN access to student URLs
        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void trackingPage_studentRole_isAllowed() throws Exception {
        mockMvc.perform(get("/tracking"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYER")
    void trackingPage_employerRole_isForbidden() throws Exception {
        mockMvc.perform(get("/tracking"))
                .andExpect(status().isForbidden());
    }

    // -------------------------------------------------------------------------
    // EMPLOYER-only URLs
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(roles = "EMPLOYER")
    void employerJobsPage_employerRole_isAllowed() throws Exception {
        when(userService.findByEmail(anyString())).thenReturn(employerUser);
        mockMvc.perform(get("/employer/jobs"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void employerJobsPage_studentRole_isForbidden() throws Exception {
        mockMvc.perform(get("/employer/jobs"))
                .andExpect(status().isForbidden());
    }

    // -------------------------------------------------------------------------
    // ADMIN-only URLs
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminUsersPage_adminRole_isAllowed() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void adminUsersPage_studentRole_isForbidden() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYER")
    void adminUsersPage_employerRole_isForbidden() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isForbidden());
    }

    // -------------------------------------------------------------------------
    // Unauthenticated access to protected URLs → redirect to login (302)
    // -------------------------------------------------------------------------

    @Test
    @WithAnonymousUser
    void profilePage_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithAnonymousUser
    void employerJobsPage_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/employer/jobs"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithAnonymousUser
    void adminUsersPage_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().is3xxRedirection());
    }
}
