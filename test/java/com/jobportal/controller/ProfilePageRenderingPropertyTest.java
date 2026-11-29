package com.jobportal.controller;

import com.jobportal.model.AppUser;
import com.jobportal.model.Role;
import com.jobportal.model.StudentProfile;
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

import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Property-based test for profile page rendering.
 *
 * // Feature: job-portal-web-app, Property 5: Profile page renders all required fields
 *
 * Validates: Requirements 3.1
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProfilePageRenderingPropertyTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private ProfileService profileService;

    @MockBean
    private FileStoreService fileStoreService;

    @MockBean
    private JobService jobService;

    @MockBean
    private ApplicationService applicationService;

    @MockBean
    private DashboardService dashboardService;

    /**
     * Generates a stream of StudentProfile test cases with various combinations
     * of name, email, skills, and resume metadata.
     */
    static Stream<StudentProfile> profileVariants() {
        return Stream.of(
            buildProfile("Alice Johnson", "alice@example.com", "Java, Spring, SQL", "resume_alice.pdf", "/store/alice.pdf", "application/pdf"),
            buildProfile("Bob Smith", "bob@example.com", "Python, Django, REST", "resume_bob.docx", "/store/bob.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            buildProfile("Carol White", "carol@example.com", "React, TypeScript, CSS", "carol_cv.pdf", "/store/carol.pdf", "application/pdf"),
            buildProfile("David Lee", "david@example.com", "C++, Algorithms, Data Structures", "david_resume.pdf", "/store/david.pdf", "application/pdf"),
            buildProfile("Eve Martinez", "eve@example.com", "Machine Learning, TensorFlow, Python", "eve.docx", "/store/eve.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            buildProfile("Frank Brown", "frank@example.com", "DevOps, Docker, Kubernetes", "frank_resume.pdf", "/store/frank.pdf", "application/pdf"),
            buildProfile("Grace Kim", "grace@example.com", "iOS, Swift, Objective-C", "grace_cv.pdf", "/store/grace.pdf", "application/pdf"),
            buildProfile("Henry Wilson", "henry@example.com", "Android, Kotlin, Java", "henry.docx", "/store/henry.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            buildProfile("Iris Chen", "iris@example.com", "Data Analysis, R, Statistics", "iris_resume.pdf", "/store/iris.pdf", "application/pdf"),
            buildProfile("Jack Davis", "jack@example.com", "Cybersecurity, Networking, Linux", "jack_cv.pdf", "/store/jack.pdf", "application/pdf"),
            // Edge cases: single-character name, minimal skills
            buildProfile("A", "a@b.com", "X", "a.pdf", "/store/a.pdf", "application/pdf"),
            // Long name (100 chars)
            buildProfile("Abcdefghij Abcdefghij Abcdefghij Abcdefghij Abcdefghij Abcdefghij Abcdefghij Abcdefghij AB", "longname@example.com", "Java", "long.pdf", "/store/long.pdf", "application/pdf"),
            // Skills with special characters
            buildProfile("Special User", "special@example.com", "C#, .NET, ASP.NET Core, SQL Server", "special.pdf", "/store/special.pdf", "application/pdf"),
            // Skills with numbers
            buildProfile("Tech User", "tech@example.com", "Java 17, Spring Boot 3, JUnit 5", "tech.pdf", "/store/tech.pdf", "application/pdf"),
            // Email with subdomain
            buildProfile("Sub Domain", "user@mail.company.org", "Scala, Akka, Play", "sub.pdf", "/store/sub.pdf", "application/pdf")
        );
    }

    private static StudentProfile buildProfile(String fullName, String email, String skills,
                                                String resumeFileName, String resumeStorePath, String resumeMimeType) {
        AppUser user = new AppUser();
        user.setId((long) (fullName.hashCode() & Integer.MAX_VALUE));
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPasswordHash("$2a$10$hashedpassword");
        user.setRole(Role.STUDENT);

        StudentProfile profile = new StudentProfile();
        profile.setId((long) (email.hashCode() & Integer.MAX_VALUE));
        profile.setUser(user);
        profile.setSkills(skills);
        profile.setResumeFileName(resumeFileName);
        profile.setResumeStorePath(resumeStorePath);
        profile.setResumeMimeType(resumeMimeType);

        return profile;
    }

    /**
     * Property 5: Profile page renders all required fields.
     *
     * For any StudentProfile with arbitrary name, email, skills, and resume metadata,
     * the rendered profile page SHALL contain the user's name, contact email, skills text,
     * and a resume download link.
     *
     * // Feature: job-portal-web-app, Property 5: Profile page renders all required fields
     *
     * Validates: Requirements 3.1
     */
    @ParameterizedTest
    @MethodSource("profileVariants")
    @WithMockUser(roles = "STUDENT")
    void profilePageRendersAllRequiredFields(StudentProfile profile) throws Exception {
        // Feature: job-portal-web-app, Property 5: Profile page renders all required fields
        AppUser user = profile.getUser();

        when(userService.findByEmail(anyString())).thenReturn(user);
        when(profileService.getProfile(any(AppUser.class))).thenReturn(profile);

        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                // Assert: user's full name is present
                .andExpect(content().string(org.hamcrest.Matchers.containsString(user.getFullName())))
                // Assert: contact email is present
                .andExpect(content().string(org.hamcrest.Matchers.containsString(user.getEmail())))
                // Assert: skills text is present
                .andExpect(content().string(org.hamcrest.Matchers.containsString(profile.getSkills())))
                // Assert: resume download link is present (href to /profile/resume/download)
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/profile/resume/download")));
    }
}
